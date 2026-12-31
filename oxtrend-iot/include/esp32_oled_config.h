#ifndef ESP32_OLED_CONFIG_H
#define ESP32_OLED_CONFIG_H

// ======================================
// ESP32 OLED (Configuração específica)
// ======================================

// === Pinos I2C (Barramento compartilhado entre OLED e ADS1115) ===
#define OLED_SDA 5
#define OLED_SCL 4
#define ADS1115_SDA 5    // Mesmo barramento I2C que OLED
#define ADS1115_SCL 4    // Mesmo barramento I2C que OLED

// === Pinos de LED ===
#define LED_STATUS 25      // LED VERMELHO para status geral (conexão, erros, etc.)
#define LED_NET 26        // LED VERDE para status de rede (conectado, tentando conectar, etc.)

// === Pino de Botão Reset ===
#define BUTTON_RESET 13

// === Configurações de Rede ===
// ESP32 OLED com WiFi

// === Informações da Placa ===
#define MCU_NAME "ESP32 OLED"
#define HAS_ETHERNET 0
#define HAS_WIFI 1
#define ADS_CHIP_1015 0

#endif // ESP32_OLED_CONFIG_H
