#ifndef ADS1115_INTERFACE_H
#define ADS1115_INTERFACE_H

#include <Arduino.h>
#include <Adafruit_ADS1X15.h>
#include "config.h"

class ADS1115Interface {
public:
    ADS1115Interface(int sdaPin, int sclPin);
    bool begin();
    void readAllChannels();
    int16_t getADCValue(int channel) const;
    float getVoltage(int channel) const;
    float convertToPressure(float voltage) const;
    float getPressure(int channel) const;
    float getRawPressure(int channel) const;
    bool isSensorFault(int channel) const;
    void setGain(adsGain_t gain);
    void setMaxVoltage(float maxV);
    void setMaxPressure(float maxP);
    float getMaxVoltage() const { return maxVoltage; }
    float getMaxPressure() const { return maxPressure; }

private:
#if ADS_CHIP_1015
    Adafruit_ADS1015 ads;
#else
    Adafruit_ADS1115 ads;
#endif
    int sdaPin;
    int sclPin;
    int16_t adcValues[4];
    float voltageValues[4];
    float pressureValues[4];
    static constexpr float SENSOR_FAULT_VOLTAGE_THRESHOLD = -0.08F;
    float maxVoltage;
    float maxPressure;
};

#endif
