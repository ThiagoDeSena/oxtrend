import json
import logging
import math
import os
import re
import urllib.error
import urllib.request
from datetime import datetime, timezone
from decimal import Decimal
from typing import Any

import boto3

logger = logging.getLogger()
logger.setLevel(logging.INFO)

OXTREND_API_URL = os.environ.get("OXTREND_API_URL", "").strip().rstrip("/")
OXTREND_API_KEY = os.environ.get("OXTREND_API_KEY", "").strip()
DYNAMODB_TABLE_NAME = os.environ.get("DYNAMODB_TABLE_NAME", "").strip()
HTTP_TIMEOUT_SECONDS = float(os.environ.get("HTTP_TIMEOUT_SECONDS", "8"))

_MAC_HEX_12_RE = re.compile(r"^[0-9A-F]{12}$")
_MAC_COLON_RE = re.compile(r"^([0-9A-F]{2}:){5}[0-9A-F]{2}$")

_dynamodb_table = (
    boto3.resource("dynamodb").Table(DYNAMODB_TABLE_NAME)
    if DYNAMODB_TABLE_NAME
    else None
)


def _first_present(data: dict[str, Any], *keys: str) -> Any:
    for key in keys:
        if key in data and data[key] is not None:
            return data[key]
    return None


def _normalize_mac(raw_mac: Any) -> str:
    """Padroniza MAC enviado pelo ESP32/WT32-ETH01 para XX:XX:XX:XX:XX:XX."""
    mac = str(raw_mac).strip().upper().replace("-", ":")
    if _MAC_HEX_12_RE.match(mac):
        mac = ":".join(mac[i : i + 2] for i in range(0, 12, 2))
    if not _MAC_COLON_RE.match(mac):
        raise ValueError(f"MAC Address inválido: {raw_mac}")
    return mac


def _parse_finite_float(value: Any, field_name: str) -> float:
    if isinstance(value, bool):
        raise ValueError(f"Valor booleano inválido para o campo numérico '{field_name}'.")
    parsed = float(value)
    if not math.isfinite(parsed):
        raise ValueError(f"Valor não finito (NaN/Inf) inválido para '{field_name}'.")
    return parsed


def _normalize_timestamp(raw_ts: Any) -> str:
    """Converte epoch (segundos/ms, numérico ou string) ou ISO-8601 para ISO-8601 UTC com offset."""
    if raw_ts is None or isinstance(raw_ts, bool):
        return datetime.now(timezone.utc).isoformat()

    if isinstance(raw_ts, (int, float)):
        if not math.isfinite(raw_ts):
            return datetime.now(timezone.utc).isoformat()
        epoch_seconds = raw_ts / 1000.0 if raw_ts > 1e12 else float(raw_ts)
        return datetime.fromtimestamp(epoch_seconds, tz=timezone.utc).isoformat()

    ts_str = str(raw_ts).strip()
    if not ts_str:
        return datetime.now(timezone.utc).isoformat()

    # Suporta epoch enviado como string pelo firmware (ex: "1765379664" ou "1765379664000")
    try:
        numeric_ts = float(ts_str)
        if math.isfinite(numeric_ts):
            epoch_seconds = numeric_ts / 1000.0 if numeric_ts > 1e12 else numeric_ts
            return datetime.fromtimestamp(epoch_seconds, tz=timezone.utc).isoformat()
    except ValueError:
        pass

    # Garante offset explícito exigido pelo OffsetDateTime do Spring Boot / Jackson
    iso_candidate = ts_str[:-1] + "+00:00" if ts_str.endswith(("Z", "z")) else ts_str
    try:
        dt = datetime.fromisoformat(iso_candidate)
        if dt.tzinfo is None:
            dt = dt.replace(tzinfo=timezone.utc)
        return dt.isoformat()
    except ValueError as exc:
        raise ValueError(f"Formato de timestamp inválido: '{ts_str}'.") from exc


def _to_dynamodb_safe(obj: Any) -> Any:
    """DynamoDB não aceita float nativo do Python; converte recursivamente para Decimal."""
    if isinstance(obj, bool):
        return obj
    if isinstance(obj, float):
        return Decimal(str(obj))
    if isinstance(obj, dict):
        return {k: _to_dynamodb_safe(v) for k, v in obj.items() if v is not None}
    if isinstance(obj, list):
        return [_to_dynamodb_safe(v) for v in obj]
    return obj


def _build_api_payload(event: dict[str, Any]) -> dict[str, Any]:
    if not isinstance(event, dict):
        raise ValueError("O evento IoT deve ser um objeto JSON.")

    mac = _first_present(event, "macAddress", "mac_address", "mac", "device_id")
    pressao = _first_present(
        event,
        "pressaoAtualBar",
        "pressao_atual_bar",
        "pressao_bar",
        "pressao",
        "pressure_bar",
    )

    if not mac:
        raise ValueError("Campo obrigatório ausente no payload IoT: macAddress / mac_address.")
    if pressao is None:
        raise ValueError("Campo obrigatório ausente no payload IoT: pressaoAtualBar / pressao_bar.")

    pressao_val = _parse_finite_float(pressao, "pressaoAtualBar")
    # Compensa pequeno ruído negativo de zero do ADC em transdutores 4-20mA / 0.5-4.5V (ex: -0.08 bar -> 0.0)
    if -1.0 <= pressao_val < 0.0:
        pressao_val = 0.0

    payload: dict[str, Any] = {
        "macAddress": _normalize_mac(mac),
        "pressaoAtualBar": round(pressao_val, 2),
        "timestampLeitura": _normalize_timestamp(
            _first_present(event, "timestampLeitura", "timestamp_leitura", "timestamp", "ts")
        ),
    }

    temperatura = _first_present(
        event, "temperaturaCelsius", "temperatura_celsius", "temperatura_c", "temperatura", "temp"
    )
    if temperatura is not None:
        payload["temperaturaCelsius"] = round(_parse_finite_float(temperatura, "temperaturaCelsius"), 2)

    bateria = _first_present(
        event, "bateriaOuTensaoVolts", "bateria_ou_tensao_volts", "bateria_v", "tensao_v", "voltage"
    )
    if bateria is not None:
        payload["bateriaOuTensaoVolts"] = round(_parse_finite_float(bateria, "bateriaOuTensaoVolts"), 2)

    rssi = _first_present(event, "rssiDbm", "rssi_dbm", "rssi")
    if rssi is not None:
        rssi_int = int(_parse_finite_float(rssi, "rssiDbm"))
        if not (-32768 <= rssi_int <= 32767):
            raise ValueError(f"Valor de rssiDbm fora do intervalo de Short (16-bit): {rssi_int}.")
        payload["rssiDbm"] = rssi_int

    firmware = _first_present(event, "versaoFirmware", "versao_firmware", "firmware")
    if firmware is not None and str(firmware).strip():
        payload["versaoFirmware"] = str(firmware).strip()

    return payload


def _save_raw_to_dynamodb(payload: dict[str, Any], raw_event: dict[str, Any]) -> None:
    if _dynamodb_table is None:
        return

    item = {
        "mac_address": payload["macAddress"],
        "timestamp_leitura": payload["timestampLeitura"],
        "pressao_atual_bar": payload["pressaoAtualBar"],
        "received_at_utc": datetime.now(timezone.utc).isoformat(),
        "raw_payload": raw_event,
    }
    _dynamodb_table.put_item(Item=_to_dynamodb_safe(item))
    logger.info("Leitura bruta salva no DynamoDB (%s) para MAC %s", DYNAMODB_TABLE_NAME, payload["macAddress"])


def _post_to_oxtrend_api(payload: dict[str, Any]) -> dict[str, Any]:
    if not OXTREND_API_URL or not OXTREND_API_KEY:
        raise RuntimeError(
            "Variáveis de ambiente obrigatórias ausentes: configure OXTREND_API_URL e OXTREND_API_KEY na Lambda."
        )

    ingestao_endpoint = f"{OXTREND_API_URL}/api/v1/telemetria/ingestao"
    body_bytes = json.dumps(payload, allow_nan=False).encode("utf-8")
    req = urllib.request.Request(
        url=ingestao_endpoint,
        data=body_bytes,
        method="POST",
        headers={
            "Content-Type": "application/json",
            "Accept": "application/json",
            "X-OxTrend-Api-Key": OXTREND_API_KEY,
        },
    )

    try:
        with urllib.request.urlopen(req, timeout=HTTP_TIMEOUT_SECONDS) as resp:
            status_code = resp.getcode()
            resp_body = resp.read().decode("utf-8")
            parsed = json.loads(resp_body) if resp_body else {}
            logger.info(
                "OxTrend API respondeu HTTP %s | MAC=%s | duplicada=%s | alertaGerado=%s",
                status_code,
                payload["macAddress"],
                parsed.get("duplicada"),
                parsed.get("alertaGerado"),
            )
            return {"httpStatus": status_code, "apiResponse": parsed}

    except urllib.error.HTTPError as exc:
        error_body = exc.read().decode("utf-8", errors="replace")
        # Erros 4xx (MAC não cadastrado, validação, chave inválida): não dispara retry infinito
        if 400 <= exc.code < 500:
            logger.error(
                "Erro 4xx rejeitado pela OxTrend API (HTTP %s) para MAC %s: %s",
                exc.code,
                payload["macAddress"],
                error_body,
            )
            return {"httpStatus": exc.code, "rejected": True, "error": error_body}

        # Erros 5xx: propaga exceção para retry / DLQ da AWS Lambda
        logger.error("Erro 5xx na OxTrend API (HTTP %s): %s", exc.code, error_body)
        raise RuntimeError(f"OxTrend API retornou HTTP {exc.code}: {error_body}") from exc

    except urllib.error.URLError as exc:
        logger.error("Falha de conexão/timeout ao chamar OxTrend API (%s): %s", ingestao_endpoint, exc.reason)
        raise RuntimeError(f"Falha de rede ao chamar OxTrend API: {exc.reason}") from exc


def lambda_handler(event: dict[str, Any], context: Any) -> dict[str, Any]:
    logger.info("Evento IoT recebido: %s", json.dumps(event, default=str))

    try:
        # Caso venha encapsulado em 'body' (ex: teste via API Gateway / Function URL)
        if isinstance(event, dict) and isinstance(event.get("body"), str):
            event = json.loads(event["body"])

        payload = _build_api_payload(event)
    except (ValueError, TypeError) as exc:
        logger.error("Payload IoT inválido descartado: %s", exc)
        return {"status": "INVALID_PAYLOAD", "error": str(exc)}

    _save_raw_to_dynamodb(payload, event)
    result = _post_to_oxtrend_api(payload)
    return {"status": "PROCESSED", "macAddress": payload["macAddress"], **result}
