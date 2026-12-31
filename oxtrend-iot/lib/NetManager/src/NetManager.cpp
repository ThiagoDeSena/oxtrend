#include "NetManager.h"

NetManager::NetManager(int statusLedPin, int errorLedPin, int buttonResetPin)
    : ledPin(statusLedPin), errorLedPin(errorLedPin), buttonResetPin(buttonResetPin), 
#if HAS_ETHERNET  
      eth(),
#endif
       wifi(statusLedPin)
{
    pinMode(ledPin, OUTPUT);
    pinMode(errorLedPin, OUTPUT);
    if (buttonResetPin >= 0)
    {
        pinMode(buttonResetPin, INPUT_PULLUP);
    }
}

void NetManager::begin()
{
#if HAS_ETHERNET
    // Só tenta Ethernet se for WT32
    if (isWT32())
    {
        eth.begin();

        // Pequeno delay para dar chance ao cabo
        delay(2000);

        if (!eth.isConnected())
        {
            Serial.println("[NET] Ethernet indisponível, iniciando WiFi...");
            wifi.begin();
        }
        else
        {
            Serial.println("[NET] Usando Ethernet");
        }
    }
    else
#endif
    {
        // Para outros MCUs, só WiFi
        Serial.println("[NET] MCU não é WT32, usando apenas WiFi...");
        wifi.begin();
    }
}

void NetManager::loop()
{
#if HAS_ETHERNET
    // Só atualiza Ethernet se for WT32
    if (isWT32())
    {
        eth.loop();
    }
#endif

    wifi.loop();

    if(isConnected())
    {
        digitalWrite(errorLedPin, LOW);
    }
    else
    {
        digitalWrite(errorLedPin, HIGH);
    }

#if HAS_ETHERNET
    if (isWT32() && eth.isConnected())
    {
        if (wifi.isConnected())
        {
            // WiFi está conectado mas Ethernet também → desconecta o WiFi
            Serial.println("[NET] Ethernet conectada, desconectando WiFi...");
            wifi.stop();
        }
        digitalWrite(ledPin, HIGH); // Prioridade Ethernet: Aceso
        return;                     // Ethernet sempre tem prioridade
    }
#endif

    if (wifi.isConnected())
    {
        digitalWrite(ledPin, HIGH); // WiFi conectado: Aceso
    }
    else
    {
        if (!wifi.isPortalActive())
        {
            static unsigned long lastWiFiRetry = 0;
            if (millis() - lastWiFiRetry > 10000)
            {
                Serial.println("[NET] Sinal perdido. Tentando reconectar ao WiFi...");
                wifi.reconnect();
                lastWiFiRetry = millis();
            }
            
        }
        digitalWrite(ledPin, (millis() % 500 < 250) ? HIGH : LOW);
    }
    
}

bool NetManager::isConnected() const
{
#if HAS_ETHERNET
    if (isWT32())
    {
        return eth.isConnected() || wifi.isConnected();
    }
#endif
    return wifi.isConnected();
    
}

bool NetManager::usingEthernet() const
{
#if HAS_ETHERNET
    if (isWT32())
    {
        return eth.isConnected();
    }
#endif
    return false;
}

bool NetManager::usingWiFi() const
{
#if HAS_ETHERNET
    if (isWT32())
    {
        return !eth.isConnected() && wifi.isConnected();
    }
#endif
    return wifi.isConnected();
    
}

bool NetManager::isWT32() const
{
    return CURRENT_MCU == 1;  // MCU_WT32 = 1
}

// Retorna true se deve resetar o ESP (WiFi desconectado > timeout e sem clientes conectados ao WiFiManager)
bool NetManager::shouldResetOnNoConnection(unsigned long timeoutMs)
{
    if (isConnected())
    {
        wifiDisconnectTime = 0;
        return false;
    }

    int clientesNoPortal = wifi.getClientsConnected();
    if (clientesNoPortal > 0)
    {
        // Usuário está tentando configurar WiFi via portal
        wifiDisconnectTime = 0;
        Serial.print("[NET] Cliente(s) no portal WiFiManager: ");
        Serial.println(clientesNoPortal);
        return false;
    }

    if (wifiDisconnectTime == 0)
    {
        wifiDisconnectTime = millis();
        Serial.println("[NET] WiFi desconectado, iniciando timer de reset (30s)...");
    }

    if (millis() - wifiDisconnectTime > timeoutMs)
    {
        Serial.println("[NET] Timeout de WiFi desconectado atingido (sem clientes no portal)");
        wifiDisconnectTime = 0;
        return true;
    }

    return false;
}

void NetManager::checkResetButton()
{
    if (buttonResetPin < 0)
        return;

    if (digitalRead(buttonResetPin) == LOW)
    {
        unsigned long pressStartTime = millis();

        // Bloqueia levemente o loop para confirmar a intenção de reset (2 segundos)
        while (digitalRead(buttonResetPin) == LOW)
        {
            if (millis() - pressStartTime > 2000)
            {
                Serial.println("[NET] Botão de reset pressionado por 3 segundos, limpando credenciais WiFi...");
                resetWiFiCredentials();

                for (int i = 0; i < 10; i++)
                {
                    digitalWrite(errorLedPin, !digitalRead(errorLedPin)); // Pisca LED de erro para feedback
                    delay(200);
                }
                
                Serial.println("[NET] Configurações WiFi resetadas. Reiniciando...");
                ESP.restart(); // Reinicia o ESP para aplicar as mudanças
            }
            delay(100);
        }
    }
}

void NetManager::resetWiFiCredentials()
{
    Serial.println("[NET] Resetando credenciais WiFi...");
    wifi.resetCredentials();
}

