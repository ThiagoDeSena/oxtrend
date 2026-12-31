// AWSClient.cpp
#include "AWSClient.h"

// Inicializa ponteiro estático
AWSClient *AWSClient::instance = nullptr;

// Construtor
AWSClient::AWSClient(
    long normalInterval,
    long initialInterval,
    unsigned long initialTime)
    : net(),
      client(net),
      normalPublishInterval(normalInterval),
      initialPublishInterval(initialInterval),
      initialDuration(initialTime),
      lastPublish(0),
      mqttReconnectAttempts(0),
      lastMqttReconnectAttempt(0)
{
    bootTime = millis();
    publishInterval = initialPublishInterval;
    instance = this; // Mantém instância acessível no callback estático
}

void AWSClient::begin(String macID, String endpoint, String cert, String key, const char *rootCA)
{
    this->deviceId = macID;
    this->awsEndpoint = endpoint;
    this->clientCert = cert;
    this->privateKey = key;
    this->caCert = rootCA;

    // Configura os tópicos conforme seu requisito: gastrack/pressure/{SERIAL}
    this->pubTopic = "gastrack/pressure/" + macID;
    this->subTopic = "gastrack/config/" + macID; // Tópico de configuração para receber parâmetros do AWS IoT Core

    // Configura os certificados na camada de rede
    net.setCACert(caCert);
    net.setCertificate(clientCert.c_str());
    net.setPrivateKey(privateKey.c_str());

    // Configura o servidor MQTT
    client.setServer(awsEndpoint.c_str(), 8883);
    client.setCallback(AWSClient::messageHandlerStatic);
}

// Conecta ao AWS IoT Core
void AWSClient::connectAWS()
{
    if (!client.connected())
    {
        Serial.print("[AWS] Tentando conectar como: ");
        Serial.println(deviceId);

        if (client.connect(deviceId.c_str()))
        {
            Serial.println("[AWS] ✓ Conectado!");
            client.subscribe(subTopic.c_str());
        }
        else
        {
            Serial.print("[AWS] ✗ Falha, rc=");
            Serial.println(client.state());
        }
    }
}

bool AWSClient::manageReconnect()
{
    const unsigned long reconnectInterval = 6000; // 6s
    const int maxReconnectAttempts = 5;

    if (client.connected())
    {
        mqttReconnectAttempts = 0;
        return true;
    }

    if (millis() - lastMqttReconnectAttempt <= reconnectInterval)
    {
        return true; // ainda dentro do intervalo entre tentativas
    }

    lastMqttReconnectAttempt = millis();

    Serial.println("⚠ Conexão MQTT perdida, tentando reconectar...");
    connectAWS();

    if (client.connected())
    {
        mqttReconnectAttempts = 0;
        Serial.println("✓ MQTT reconectado com sucesso!");
        return true;
    }

    mqttReconnectAttempts++;
    Serial.print("Tentativa ");
    Serial.print(mqttReconnectAttempts);
    Serial.println(" falhou.");

    if (mqttReconnectAttempts >= maxReconnectAttempts)
    {
        return false; // sinaliza reboot no main
    }

    return true; // continuar tentando
}

// Publica mensagem MQTT, incluindo identificador do sensor
void AWSClient::publishMessage(int sensorId, int valorADC, float pressao)
{
    // Monta o JSON
    StaticJsonDocument<400> doc;
    doc["sensor_id"] = sensorId;
    doc["ADC"] = valorADC;
    doc["Pressao_bar"] = pressao;
    doc["device_id"] = deviceId;

    char jsonBuffer[512];
    serializeJson(doc, jsonBuffer);

    // Publica no tópico AWS
    bool published = client.publish(pubTopic.c_str(), jsonBuffer);

    if (published)
    {
        Serial.println("✓ Dados enviados com sucesso:");
        Serial.println(jsonBuffer);
        lastPublish = millis(); // Atualiza o tempo do último envio
    }
    else
    {
        Serial.println("✗ Falha ao enviar dados MQTT");
    }
}

// Deve ser chamado periodicamente no loop()
void AWSClient::loop()
{
    client.loop();
}

// Verifica se está conectado
bool AWSClient::isConnected()
{
    return client.connected();
}

// Getters
unsigned long AWSClient::getLastPublish() const
{
    return lastPublish;
}

// Intervalo de publicação em ms
long AWSClient::getPublishInterval() const
{
    if (millis() - bootTime < initialDuration)
    {
        return initialPublishInterval; // ainda está no período inicial
    }

    return normalPublishInterval; // retorna o intervalo normal
}

// Callback estático -> chama o método da instância
void AWSClient::messageHandlerStatic(char *topic, byte *payload, unsigned int length)
{
    if (instance)
    {
        instance->messageHandler(topic, payload, length);
    }
}

// Função auxiliar para remover vírgulas sobressalentes antes de '}' ou ']'
static void sanitizeJsonTrailingCommas(String &json) {
    bool inQuotes = false;
    int lastCommaIndex = -1;

    for (size_t i = 0; i < json.length(); i++) {
        char c = json[i];
        if (c == '\\' && inQuotes) {
            i++; // Ignora caractere de escape
            continue;
        }
        if (c == '"') {
            inQuotes = !inQuotes;
            if (inQuotes) {
                lastCommaIndex = -1;
            }
            continue;
        }

        if (!inQuotes) {
            if (c == ',') {
                lastCommaIndex = i;
            } else if (c == '}' || c == ']') {
                if (lastCommaIndex != -1) {
                    json[lastCommaIndex] = ' '; // Substitui a vírgula sobressalente por espaço
                    lastCommaIndex = -1;
                }
            } else if (!isspace(c)) {
                lastCommaIndex = -1;
            }
        }
    }
}

// Handler de mensagens recebidas
void AWSClient::messageHandler(char *topic, byte *payload, unsigned int length)
{
    Serial.print("[MQTT] Mensagem recebida no tópico: ");
    Serial.println(topic);

    // Converte o payload de bytes para String
    String messageStr = "";
    for (unsigned int i = 0; i < length; i++) {
        messageStr += (char)payload[i];
    }
    
    Serial.print("[MQTT] Conteúdo: ");
    Serial.println(messageStr);

    // Sanitiza vírgulas sobrando no final antes de '}'
    sanitizeJsonTrailingCommas(messageStr);

    // Processa o JSON
    StaticJsonDocument<512> doc;
    DeserializationError error = deserializeJson(doc, messageStr);

    if (error) {
        Serial.print("[-] Falha no parse do JSON de configuração: ");
        Serial.println(error.c_str());
        return;
    }

    // Atualiza parâmetros internos da própria classe AWSClient
    if (doc.containsKey("publishInterval")) {
        setNormalPublishInterval(doc["publishInterval"]);
        Serial.print("[Config] Intervalo de publicação AWS atualizado para: ");
        Serial.println(normalPublishInterval);
    }

    // Repassa a string do JSON para a main.cpp atualizar o resto e salvar na Flash
    if (configCallback != nullptr) {
        configCallback(messageStr);
    }
}

void AWSClient::setConfigCallback(ConfigCallback cb) {
    configCallback = cb;
}

void AWSClient::setNormalPublishInterval(long interval) {
    normalPublishInterval = interval;
}