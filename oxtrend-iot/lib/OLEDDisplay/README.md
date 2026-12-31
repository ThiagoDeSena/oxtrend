# OLEDDisplay Class

Classe para controlar um display OLED SSD1306 (128x64) em projetos com ESP32.

## Características

- ✅ Exibe o serial (deviceMacID) sempre no topo do display
- ✅ Mostra dados de um sensor (pressão e valor ADC)
- ✅ Suporta exibição de até 4 sensores simultaneamente
- ✅ Integração condicional via `#if HAS_OLED` (apenas para dispositivos com OLED)
- ✅ Mensagens de status customizadas

## Requisitos

- Biblioteca: `Adafruit_SSD1306`
- Pinos I2C: Configuráveis via `OLED_SDA` e `OLED_SCL`

## Uso Básico

### 1. Configuração de Pinos (em `esp32_oled_config.h`)

```cpp
#define OLED_SDA 5
#define OLED_SCL 4
```

### 2. Inicialização (no `setup()`)

```cpp
#if HAS_OLED
if (!oledDisplay.begin(deviceMacID.c_str()))
{
    Serial.println("Falha ao inicializar OLED");
}
#endif
```

### 3. Métodos Disponíveis

#### `updateDisplay(sensorID, pressureValue, adcValue)`
Atualiza a exibição com dados de um único sensor:
```cpp
oledDisplay.updateDisplay(1, ads1115.getPressure(0), ads1115.getADCValue(0));
```

Resultado no display:
```
ID: A1B2C3D4E5F6G7H8
────────────────────
Sensor: 1
Pressao: 1.23 bar
ADC: 2048
Connected
```

#### `updateAllSensors(pressures[], adcValues[])`
Atualiza a exibição com todos os 4 sensores:
```cpp
float pressures[4] = {ads1115.getPressure(0), ads1115.getPressure(1), ...};
uint16_t adcValues[4] = {ads1115.getADCValue(0), ads1115.getADCValue(1), ...};
oledDisplay.updateAllSensors(pressures, adcValues);
```

Resultado no display:
```
ID: A1B2C3D4E5F6G7H8
────────────────────
S1: 1.23bar 2048
S2: 1.45bar 2345
S3: 0.98bar 1998
S4: 2.10bar 3120
```

#### `showStatus(statusMessage)`
Exibe uma mensagem de status grande:
```cpp
oledDisplay.showStatus("Inicializando");
oledDisplay.showStatus("Conectado!");
oledDisplay.showStatus("Erro");
```

#### `clear()`
Limpa o display:
```cpp
oledDisplay.clear();
```

## Integração Condicional

A classe foi projetada para ser compilada **apenas quando `HAS_OLED = 1`** no `config.h`:

### No `main.cpp`:
```cpp
#if HAS_OLED
#include <OLEDDisplay.h>
OLEDDisplay oledDisplay(OLED_SDA, OLED_SCL);
#endif
```

### Chamadas no código:
```cpp
#if HAS_OLED
oledDisplay.updateDisplay(1, pressure, adc);
#endif
```

**Resultado:** Código compilado apenas para dispositivos com OLED; para WT32-ETH01 ou ESP32-C5, o preprocessor remove completamente essas chamadas.

## Layout do Display

```
┌─────────────────────────┐
│ ID: A1B2C3D4E5F6G7H8   │ ← Serial (sempre visível)
├─────────────────────────┤ ← Separador
│ Sensor: 1              │
│ Pressao: 1.23 bar      │
│ ADC: 2048              │
│                        │
│ Connected              │ ← Status
└─────────────────────────┘
```

## Exemplo de Uso Completo

```cpp
void loop()
{
    ads1115.readAllChannels();
    
    // A cada 1 segundo, atualiza o display com o primeiro sensor
    if (agora - ultimoTempo >= 1000)
    {
        ultimoTempo = agora;
        
        #if HAS_OLED
        oledDisplay.updateDisplay(1, ads1115.getPressure(0), ads1115.getADCValue(0));
        #endif
    }
    
    // A cada 5 minutos, publica dados
    if (millis() - awsClient.getLastPublish() >= 300000)
    {
        for (int i = 0; i < 4; ++i)
        {
            awsClient.publishMessage(i + 1, ads1115.getADCValue(i), ads1115.getPressure(i));
        }
    }
}
```

## Verificação de Inicialização

Para verificar se o OLED foi inicializado com sucesso:

```cpp
if (oledDisplay.isInitialized())
{
    Serial.println("OLED pronto");
}
else
{
    Serial.println("OLED não disponível ou falhou");
}
```

## Notas

- O serial do dispositivo (deviceMacID) é armazenado na instância e sempre exibido no topo
- O separador visual ajuda a organizar o conteúdo
- A biblioteca Adafruit_SSD1306 é uma dependência obrigatória
- Endereço I2C padrão: `0x3C`
