#ifndef WT32_CONFIG_H
#define WT32_CONFIG_H

// ======================================
// WT32-ETH01 (ESP32 com Ethernet)
// ======================================

// === Pinos I2C para ADS1115 ===
#define ADS1115_SDA 14
#define ADS1115_SCL 4

// === Pinos de LED ===
#define LED_NET 15        // LED de conexão de rede
#define LED_STATUS 2      // LED de status geral

// === Pino de Botão Reset ===
// Usa resistor externo de pull-up (10kΩ) pois o pino não tem pull-up interno
#define BUTTON_RESET 35

// === Configurações de Rede ===
// WT32-ETH01 usa Ethernet com os pinos padrão da placa
// Ethernet usa: GPIO17 (MOSI), GPIO16 (MISO), GPIO23 (CLK), GPIO5 (CS)

// === Informações da Placa ===
#define MCU_NAME "WT32-ETH01"
#define HAS_ETHERNET 1
#define HAS_WIFI 1        // Tem WiFi também como backup

#endif // WT32_CONFIG_H
