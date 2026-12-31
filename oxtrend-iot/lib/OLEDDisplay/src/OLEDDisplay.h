#ifndef OLED_DISPLAY_H
#define OLED_DISPLAY_H

#include <Arduino.h>
#include "config.h"

#if USE_TFT_DISPLAY
    #include <TFT_eSPI.h>
#else
    #include <Wire.h>
    #include <Adafruit_GFX.h>
    #include <Adafruit_SSD1306.h>
    #define SCREEN_WIDTH 128
    #define SCREEN_HEIGHT 64
#endif

enum DisplayScreen
{
    SCREEN_SENSORS = 0,
    SCREEN_CONFIG = 1
};

class OLEDDisplay
{
private:
#if USE_TFT_DISPLAY
    TFT_eSPI display;
#else
    Adafruit_SSD1306 display;
    uint8_t sdaPin;
    uint8_t sclPin;
#endif
    String deviceSerial;
    bool initialized;
    DisplayScreen currentScreen;

public:
#if USE_TFT_DISPLAY
    OLEDDisplay();
#else
    OLEDDisplay(uint8_t sda, uint8_t scl);
#endif
    bool begin(const char *deviceMacID);
    void updateDisplay(uint8_t sensorID, float pressureValue, uint16_t adcValue);
    void showStatus(const char *statusMessage);
    void updateAllSensors(float pressures[4], uint16_t adcValues[4]);
    void clear();
    void showConfigUpdate(long pubInterval, long sensInterval, float maxP, float maxV, const char *title = "NOVA CONFIG");
    bool isInitialized() const { return initialized; }

    DisplayScreen getCurrentScreen() const { return currentScreen; }
    void setScreen(DisplayScreen screen);
    void toggleScreen();
};

#endif // OLED_DISPLAY_H
