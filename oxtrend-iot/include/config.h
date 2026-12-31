#ifndef CONFIG_H
#define CONFIG_H

// Definições de MCU disponíveis
#define MCU_WT32         1
#define MCU_ESP32_OLED   2
#define MCU_ESP32_C5     3
#define MCU_LILYGO_TDISPLAY 4

// Verifica se CURRENT_MCU foi definido via build
#ifndef CURRENT_MCU
    #error "Defina CURRENT_MCU no platformio.ini via -D CURRENT_MCU=MCU_WT32 (ou outro)"
#endif

// Inclui configurações específicas do MCU
#if CURRENT_MCU == MCU_WT32
    #include "wt32_config.h"
    #define HAS_OLED 0
    #define WIFI_5GHZ 0
    #define USE_TFT_DISPLAY 0
    
#elif CURRENT_MCU == MCU_ESP32_OLED
    #include "esp32_oled_config.h"
    #define HAS_OLED 1
    #define WIFI_5GHZ 0
    #define USE_TFT_DISPLAY 0
    
#elif CURRENT_MCU == MCU_ESP32_C5
    #include "esp32_c5_config.h"
    #define HAS_OLED 0
    #define WIFI_5GHZ 1
    #define USE_TFT_DISPLAY 0

#elif CURRENT_MCU == MCU_LILYGO_TDISPLAY
    #include "lilygo_tdisplay_config.h"
    #define HAS_OLED 1
    #define WIFI_5GHZ 0
    #define USE_TFT_DISPLAY 1
    
#else
    #error "CURRENT_MCU inválido. Use MCU_WT32, MCU_ESP32_OLED ou MCU_ESP32_C5"
#endif

// ===== Configurações de Backend e API =====
#define API_KEY "gstrk-prod-1812af55-ab9e-7c56-e572-12296f0d976f"
#define BACKEND_URL "http://100.48.93.142:8080"

#endif // CONFIG_H
