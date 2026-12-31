#include "ProvisioningManager.h"

ProvisioningManager::ProvisioningManager(StorageManager &storage, const char* serial, const char* apiKey, const char* baseUrl)
    : _storage(storage), _serial(serial), _apiKey(apiKey), _baseUrl(baseUrl) {}

bool ProvisioningManager::isAlreadyProvisioned() {
    // Verifica se os três arquivos fundamentais existem
    return _storage.exists(getCertPath()) && 
           _storage.exists(getPrivKeyPath()) && 
           _storage.exists(getEndpointPath());
}

bool ProvisioningManager::fetchCredentials(bool networkAvailable) {
    if (!networkAvailable) {
        Serial.println("[-] Erro: Sem conexão de rede para provisionar");
        return false;
    }

    HTTPClient http;
    // Monta a URL: http://ip:8080/api/v1/devices/SERIAL/credentials
    String url = String(_baseUrl) + "/api/v1/devices/" + String(_serial) + "/credentials";
    
    Serial.printf("[+] Solicitando credenciais em: %s\n", url.c_str());
    
    http.begin(url);
    http.addHeader("X-Device-Api-Key", _apiKey);
    http.setTimeout(10000); // 10 segundos de timeout para redes lentas
    
    int httpCode = http.GET();

    if (httpCode == HTTP_CODE_OK) {
        String payload = http.getString();
        Serial.println("[DEBUG] Resposta recebida da API:");
        Serial.println(payload); // Imprime o payload recebido do back para debug
        bool success = saveCredentials(payload);
        http.end();
        return success;
    } else {
        Serial.printf("[-] Erro na API: %s (Código: %d)\n", http.errorToString(httpCode).c_str(), httpCode);
        http.end();
        return false;
    }
}

bool ProvisioningManager::saveCredentials(String jsonPayload) {
    StaticJsonDocument<4096> doc; // Certificados são grandes, alocando espaço suficiente
    DeserializationError error = deserializeJson(doc, jsonPayload);

    if (error) {
        Serial.print("[-] Erro ao processar JSON da API: ");
        Serial.println(error.c_str());
        return false;
    }

    // Extrai os campos do JSON
    const char* cert = doc["certificatePem"];
    const char* key = doc["privateKey"];
    const char* endpoint = doc["iotEndpoint"];

    if (!cert || !key || !endpoint) {
        Serial.println("[-] JSON incompleto recebido da API");
        return false;
    }

    // Salva individualmente na Flash via StorageManager
    bool s1 = _storage.writeFile(getCertPath(), cert);
    bool s2 = _storage.writeFile(getPrivKeyPath(), key);
    bool s3 = _storage.writeFile(getEndpointPath(), endpoint);

    if (s1 && s2 && s3) {
        Serial.println("[+] Credenciais da AWS salvas com sucesso na Flash!");
        return true;
    }

    return false;
}