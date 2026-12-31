#include "WiFiInterface.h"
#include <WiFi.h>

WiFiInterface::WiFiInterface(int pin)
    : ledPin(pin), connected(false), portalActive(false)
{}

bool WiFiInterface::begin()
{
    pinMode(ledPin, OUTPUT);
    // Habilita modo AP+STA para que o portal de configuração AP seja criado
    WiFi.mode(WIFI_AP_STA);
    WiFi.setAutoReconnect(true);

    wm.setConfigPortalBlocking(false); // Não bloqueia — será processado no loop()
    wm.setConfigPortalTimeout(0);    // 2 minutos para configuração via portal

    // Limpa credenciais salvas para forçar o portal a aparecer na primeira inicialização
    // (Se quiser reutilizar credenciais, comente a linha abaixo)
    //wm.resetSettings();
    
    // Tenta conectar automaticamente a uma rede salva (se houver)
    bool res = wm.autoConnect("Inteligas", "12345678");

    if (!res) {
        Serial.println("[WiFi] autoConnect não conectou — iniciando portal...");
        // Inicia o portal em modo não-bloqueante; será processado continuamente no loop()
        wm.startConfigPortal("Inteligas", "12345678");
        portalActive = true; // Marca que o portal está ativo
        Serial.println("[WiFi] Portal ativo! Aguardando configuração do usuário...");
    }

    if (res && WiFi.status() == WL_CONNECTED) {
        Serial.print("[WiFi] IP: ");
        Serial.println(WiFi.localIP());
        connected = true;
        portalActive = false;
    }
    
    return res;
}

void WiFiInterface::loop()
{
    wm.process(); // Processa portal de configuração continuamente (crítico!)
    
    bool currentlyConnected = (WiFi.status() == WL_CONNECTED);
    int clientesNoPortal = WiFi.softAPgetStationNum();

    // Se há clientes no portal (usuário está configurando), permanece no portal
    if (portalActive && clientesNoPortal > 0) {
        static unsigned long lastClientInfo = 0;
        if (millis() - lastClientInfo > 5000) {
            Serial.print("[WiFi] Cliente(s) no portal: ");
            Serial.println(clientesNoPortal);
            lastClientInfo = millis();
        }
        return; // Continua aguardando configuração
    }

    // Se estava no portal e agora conectou, marca portal como inativo
    if (portalActive && currentlyConnected) {
        Serial.println("[WiFi] Conectado via portal!");
        portalActive = false;
        connected = true;
        return;
    }

    // Se perdeu a conexão, tenta reconectar sem bloquear o fluxo total
    if (!currentlyConnected && connected) {
        connected = false;
    } 
    else if (currentlyConnected && !connected) {
        Serial.println("[WiFi] Reconectado!");
        connected = true;
    }
}

bool WiFiInterface::isConnected() const
{
    return connected;
}

int WiFiInterface::getClientsConnected() const
{
    return WiFi.softAPgetStationNum();
}

void WiFiInterface::resetCredentials()
{
    wm.resetSettings();
}

void WiFiInterface::stop()
{
    Serial.println("[WiFi] Desligando interface WiFi...");
    WiFi.disconnect(true); // Desconecta wifi
    connected = false;
    Serial.println("[WiFi] Interface WiFi parada.");
}

void WiFiInterface::reconnect()
{
    if (!portalActive) {
        Serial.println("[WiFi] Roteador caiu. Tentando reconexão nativa...");
        WiFi.disconnect();
        WiFi.reconnect();
    }
}