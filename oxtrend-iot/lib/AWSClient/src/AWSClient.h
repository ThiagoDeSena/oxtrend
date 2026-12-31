// AWSClient.h
#ifndef AWSCLIENT_H
#define AWSCLIENT_H

#include <Arduino.h>
#include <WiFiClientSecure.h>
#include <PubSubClient.h>
#include <ArduinoJson.h>
#include <Heartbeat.h>

class AWSClient
{
public:
    typedef void (*ConfigCallback)(String jsonPayload);

private:
    WiFiClientSecure net;
    PubSubClient client;
    String deviceId;
    String awsEndpoint;
    String pubTopic;
    String subTopic;
    const char *caCert;
    String clientCert;
    String privateKey;
    unsigned long lastPublish;     // guarda o último tempo em que publicou
    long publishInterval;          // intervalo de publicação da mensagem
    unsigned long bootTime;        // tempo de boot do dispositivo
    long initialPublishInterval;   // intervalo inicial para a primeira publicação
    long normalPublishInterval;    // intervalo normal para publicações subsequentes
    unsigned long initialDuration; // duração do intervalo inicial

    // Handler de mensagens recebidas
    static void messageHandlerStatic(char *topic, byte *payload, unsigned int length);
    void messageHandler(char *topic, byte *payload, unsigned int length);

    // Ponteiro estático para manter referência da instância
    static AWSClient *instance;

    // Controle de reconexão MQTT
    int mqttReconnectAttempts;
    unsigned long lastMqttReconnectAttempt;

    ConfigCallback configCallback = nullptr;

public:
    // Construtor
    AWSClient(
        long normalInterval,
        long initialInterval = 5000,
        unsigned long initialTime = 60000);

    void begin(String macID, String endpoint, String cert, String key, const char *rootCA);
    void connectAWS();
    void loop();
    void publishMessage(int sensorId, int valorADC, float pressao);
    bool isConnected();

    bool manageReconnect();

    unsigned long getLastPublish() const;
    long getPublishInterval() const;
    
    void setConfigCallback(ConfigCallback cb);
    void setNormalPublishInterval(long interval);
};

#endif