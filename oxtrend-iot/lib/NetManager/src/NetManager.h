#pragma once
#include <Arduino.h>
#include "WiFiInterface.h"

#if HAS_ETHERNET
    #include "EthInterface.h"
#endif

class NetManager {
public:
    NetManager(int wifiLedPin, int errorLedPin, int buttonResetPin = -1);

    void begin();
    void loop();
    bool isConnected() const;

    bool usingEthernet() const;
    bool usingWiFi() const;
    bool isWT32() const;

    bool shouldResetOnNoConnection(unsigned long timeoutMs);

    void resetWiFiCredentials();
    void checkResetButton(); // Verifica se o botão de reset foi pressionado para limpar credenciais WiFi

private:
#if HAS_ETHERNET
    EthInterface eth;
#endif
    WiFiInterface wifi;
    int ledPin;
    int errorLedPin;
    int buttonResetPin;
    unsigned long wifiDisconnectTime = 0;
};
