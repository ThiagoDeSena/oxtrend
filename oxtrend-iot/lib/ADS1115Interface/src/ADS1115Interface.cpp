#include "ADS1115Interface.h"

ADS1115Interface::ADS1115Interface(int sdaPin, int sclPin)
    : sdaPin(sdaPin), sclPin(sclPin), maxVoltage(3.3f), maxPressure(250.0f)
{
    for (int i = 0; i < 4; i++) {
        adcValues[i] = 0;
        voltageValues[i] = 0.0;
        pressureValues[i] = 0.0;
    }
}

bool ADS1115Interface::begin()
{
    Wire.begin(sdaPin, sclPin);
    
    if (!ads.begin())
    {
        Serial.println("[-] Falha ao inicializar ADS1X15");
        return false;
    }

#if ADS_CHIP_1015
    Serial.println("[+] ADS1015 inicializado com sucesso");
#else
    Serial.println("[+] ADS1115 inicializado com sucesso");
#endif
    
    // Configura o ganho padrão
    ads.setGain(GAIN_ONE);  // +/- 4.096V
    
    return true;
}

void ADS1115Interface::readAllChannels()
{
    for (int i = 0; i < 4; i++) {
        adcValues[i] = ads.readADC_SingleEnded(i);
        
        voltageValues[i] = ads.computeVolts(adcValues[i]);
        
        pressureValues[i] = convertToPressure(voltageValues[i]);
    }
}

int16_t ADS1115Interface::getADCValue(int channel) const
{
    if (channel < 0 || channel > 3) {
        return 0;
    }
    return adcValues[channel];
}

float ADS1115Interface::getVoltage(int channel) const
{
    if (channel < 0 || channel > 3) {
        return 0.0;
    }
    return voltageValues[channel];
}

float ADS1115Interface::convertToPressure(float voltage) const
{
    if (maxVoltage <= 0.0f) {
        return 0.0f; // Evita divisão por zero
    }
    // Converte tensão (0-3.3V) para pressão (0-250 bar)
    // Formula: pressão = (voltagem / 3.3) * 250
    return (voltage / maxVoltage) * maxPressure;
}

float ADS1115Interface::getPressure(int channel) const
{
    if (channel < 0 || channel > 3) {
        return 0.0;
    }
    return pressureValues[channel] < 0.0f ? 0.0f : pressureValues[channel];
}

float ADS1115Interface::getRawPressure(int channel) const
{
    if (channel < 0 || channel > 3) {
        return 0.0;
    }
    return pressureValues[channel];
}

bool ADS1115Interface::isSensorFault(int channel) const
{
    if (channel < 0 || channel > 3) {
        return true;
    }
    return voltageValues[channel] < SENSOR_FAULT_VOLTAGE_THRESHOLD;
}

void ADS1115Interface::setGain(adsGain_t gain)
{
    ads.setGain(gain);
    
    // Log do ganho configurado
    Serial.print("[ADS1115] Ganho configurado: ");
    switch (gain) {
        case GAIN_TWOTHIRDS:
            Serial.println("+/- 6.144V");
            break;
        case GAIN_ONE:
            Serial.println("+/- 4.096V");
            break;
        case GAIN_TWO:
            Serial.println("+/- 2.048V");
            break;
        case GAIN_FOUR:
            Serial.println("+/- 1.024V");
            break;
        case GAIN_EIGHT:
            Serial.println("+/- 0.512V");
            break;
        case GAIN_SIXTEEN:
            Serial.println("+/- 0.256V");
            break;
        default:
            Serial.println("Desconhecido");
    }
}

void ADS1115Interface::setMaxVoltage(float maxV) {
    if (maxV > 0) {
        maxVoltage = maxV;
    }
}

void ADS1115Interface::setMaxPressure(float maxP) {
    if (maxP > 0) {
        maxPressure = maxP;
    }
}