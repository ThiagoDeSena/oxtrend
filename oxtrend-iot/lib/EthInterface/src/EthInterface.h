#pragma once
#include <Arduino.h>
#include <WiFi.h>
#include <ETH.h>

class EthInterface {
public:
    bool begin();
    void loop();
    bool isConnected() const;

private:
    static void onEvent(WiFiEvent_t event);
    static bool ethConnected;
};
