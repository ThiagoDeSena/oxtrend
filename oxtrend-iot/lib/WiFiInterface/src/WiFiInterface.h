#pragma once
#include <Arduino.h>
#include <WiFiManager.h>

class WiFiInterface {
public:
    WiFiInterface(int ledPin);

    bool begin();
    void loop();
    bool isConnected() const;
    int getClientsConnected() const; // Retorna número de clientes no portal
    void resetCredentials();
    void stop();
    bool isPortalActive() const { return portalActive; }
    void reconnect();

private:
    WiFiManager wm;
    int ledPin;
    bool connected;
    bool portalActive; // Controla se o portal está ativo
};
