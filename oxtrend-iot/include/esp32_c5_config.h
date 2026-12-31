#ifndef ESP32_C5_CONFIG_H
#define ESP32_C5_CONFIG_H

// ======================================
// ESP32-C5 (Configuração específica)
// ======================================

// === Pinos I2C para ADS1115 ===
// Defina os pinos SDA e SCL apropriados para seu ESP32-C5
#define ADS1115_SDA 5
#define ADS1115_SCL 4

// === Pinos de LED ===
#define LED_STATUS 2      // LED de status geral
#define LED_NET 15        // LED de conexão de rede

// === Pino de Botão Reset ===
#define BUTTON_RESET 13

// === Configurações de Rede ===
// ESP32-C5 com WiFi 5GHz

// === Informações da Placa ===
#define MCU_NAME "ESP32-C5"
#define HAS_ETHERNET 0
#define HAS_WIFI 1

#endif // ESP32_C5_CONFIG_H
