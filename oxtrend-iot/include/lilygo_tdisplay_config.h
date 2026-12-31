#ifndef LILYGO_TDISPLAY_CONFIG_H
#define LILYGO_TDISPLAY_CONFIG_H

// ======================================
// LilyGO T-Display (Configuração específica)
// ======================================

// === Pinos I2C (dedicados ao ADS1115) ===
// Obs: os pinos do display TFT (MOSI=19, SCLK=18, CS=5, DC=16, RST=23, BL=4)
// são configurados via build_flags da TFT_eSPI, não aqui.
#define ADS1115_SDA 21
#define ADS1115_SCL 22

// === Pinos de LED ===
#define LED_STATUS 25      // LED VERMELHO para status geral (conexão, erros, etc.)
#define LED_NET 26          // LED VERDE para status de rede (conectado, tentando conectar, etc.)

// === Pino de Botão Reset ===
// Usa um dos botões físicos já embutidos na placa (sem fiação extra)
#define BUTTON_RESET 27

// === Configurações de Rede ===
// LilyGO T-Display com WiFi

// === Informações da Placa ===
#define MCU_NAME "LilyGO T-Display"
#define HAS_ETHERNET 0
#define HAS_WIFI 1
#define ADS_CHIP_1015 1

#endif // LILYGO_TDISPLAY_CONFIG_H