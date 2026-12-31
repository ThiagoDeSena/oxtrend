#include "EthInterface.h"
#include <ETH.h>

#define ETH_PHY_TYPE  ETH_PHY_LAN8720
#define ETH_PHY_ADDR  1
#define ETH_PHY_POWER 16
#define ETH_PHY_MDC   23
#define ETH_PHY_MDIO  18
#define ETH_CLK_MODE  ETH_CLOCK_GPIO0_IN

bool EthInterface::ethConnected = false;

bool EthInterface::begin()
{
    WiFi.onEvent(EthInterface::onEvent);

    ETH.begin(
        ETH_PHY_ADDR,
        ETH_PHY_POWER,
        ETH_PHY_MDC,
        ETH_PHY_MDIO,
        ETH_PHY_TYPE,
        ETH_CLK_MODE
    );

    Serial.println("[ETH] Inicializando...");
    return true;
}

void EthInterface::loop()
{
    // Ethernet é orientado a eventos → nada aqui por enquanto
}

bool EthInterface::isConnected() const
{
    return ethConnected;
}

void EthInterface::onEvent(WiFiEvent_t event)
{
    switch (event)
    {
    case ARDUINO_EVENT_ETH_GOT_IP:
        Serial.print("[ETH] IP: ");
        Serial.println(ETH.localIP());
        ethConnected = true;
        break;

    case ARDUINO_EVENT_ETH_DISCONNECTED:
    case ARDUINO_EVENT_ETH_STOP:
        ethConnected = false;
        Serial.println("[ETH] Desconectado");
        break;

    default:
        break;
    }
}
