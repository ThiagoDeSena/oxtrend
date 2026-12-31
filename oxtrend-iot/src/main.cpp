#include "secrets.h"
#include "config.h"
#include <NetManager.h>
#include <Heartbeat.h>
#include <AWSClient.h>
#include <StorageManager.h>
#include <ProvisioningManager.h>
#include <ADS1115Interface.h>

#include <ButtonHandler.h>

#if HAS_OLED
#include <OLEDDisplay.h>
#endif

// Instâncias das classes
StorageManager storage;
NetManager netManager(LED_NET, LED_STATUS);
ButtonHandler userButton(BUTTON_RESET, 30, 5000);
ADS1115Interface ads1115(ADS1115_SDA, ADS1115_SCL);
AWSClient awsClient(5000,5000,60000);

#if HAS_OLED
    #if USE_TFT_DISPLAY
        OLEDDisplay oledDisplay;
    #else
        OLEDDisplay oledDisplay(OLED_SDA, OLED_SCL);
    #endif
#endif

String deviceMacID;

unsigned long ultimoTempo_Sensores = 0;
unsigned long INTERVALO_SENSORES = 1000;

// Variáveis para controle da tela de configuração
bool showConfigMode = false;
unsigned long configDisplayStartTime = 0;
const unsigned long CONFIG_DISPLAY_DURATION = 20000; // 20 segundos

void initializeOLED();
void initializeStorage();
void initializeADS1115();
void initializeProvisioningFlow(ProvisioningManager &prov);
void initializeAWSConnection(ProvisioningManager &prov);

// Função acionada quando o AWSClient recebe uma nova configuração
void onMqttConfigReceived(String configJson) {
    StaticJsonDocument<512> doc;
    deserializeJson(doc, configJson);
    bool updated = false;

    // Atualiza o parâmetro da main.cpp
    if (doc.containsKey("sensorInterval")) {
        INTERVALO_SENSORES = doc["sensorInterval"];
        Serial.print("[MAIN] INTERVALO_SENSORES atualizado para: ");
        Serial.println(INTERVALO_SENSORES);
        updated = true;
    }

    if (doc.containsKey("maxPressure")) {
        ads1115.setMaxPressure(doc["maxPressure"]);
        Serial.print("[MAIN] Fundo de escala da Pressão atualizado para: ");
        Serial.println((float)doc["maxPressure"]);
        updated = true;
    }

    if (doc.containsKey("maxVoltage")) {
        ads1115.setMaxVoltage(doc["maxVoltage"]);
        Serial.print("[MAIN] Fundo de escala da Tensão atualizado para: ");
        Serial.println((float)doc["maxVoltage"]);
        updated = true;
    }
    // Se houve mudança (ou na main ou na AWS), mescla e salva na memória Flash (LittleFS)
    if (updated || doc.containsKey("publishInterval")) {
        StaticJsonDocument<512> savedDoc;

        // 1. Se já existe /config.json, carrega os dados atuais para não perder nenhum parâmetro
        if (storage.exists("/config.json")) {
            String savedConfig = storage.readFile("/config.json");
            deserializeJson(savedDoc, savedConfig);
        }

        // 2. Mescla todas as chaves recebidas no novo JSON
        for (JsonPair kv : doc.as<JsonObject>()) {
            savedDoc[kv.key()] = kv.value();
        }

        // 3. Garante que os parâmetros fundamentais fiquem preenchidos se o arquivo era novo/vazio
        if (!savedDoc.containsKey("sensorInterval")) savedDoc["sensorInterval"] = INTERVALO_SENSORES;
        if (!savedDoc.containsKey("publishInterval")) savedDoc["publishInterval"] = awsClient.getPublishInterval();
        if (!savedDoc.containsKey("maxPressure")) savedDoc["maxPressure"] = ads1115.getMaxPressure();
        if (!savedDoc.containsKey("maxVoltage")) savedDoc["maxVoltage"] = ads1115.getMaxVoltage();

        // 4. Salva o JSON mesclado de volta na memória Flash
        String mergedConfig;
        serializeJson(savedDoc, mergedConfig);
        storage.writeFile("/config.json", mergedConfig.c_str());

        Serial.println("[MAIN] Novas configurações mescladas e salvas no LittleFS de forma permanente.");
        Serial.print("[MAIN] Configuração atual completa: ");
        Serial.println(mergedConfig);
    }

    // --- NOVA LÓGICA PARA MOSTRAR NA TELA ---
    #if HAS_OLED
    showConfigMode = true;
    configDisplayStartTime = millis(); // Marca o momento em que a tela apareceu
    
    // Chama o display passando os dados atualizados do sistema
    oledDisplay.showConfigUpdate(
        awsClient.getPublishInterval(), 
        INTERVALO_SENSORES, 
        ads1115.getMaxPressure(), 
        ads1115.getMaxVoltage()
    );
    #endif
}

// Função para ler as configurações salvas caso o ESP32 seja reiniciado
void loadSavedConfig() {
    if (storage.exists("/config.json")) {
        Serial.println("[MAIN] Carregando configurações salvas do LittleFS...");
        String savedConfig = storage.readFile("/config.json");
        
        StaticJsonDocument<512> doc;
        if (!deserializeJson(doc, savedConfig)) {
            if (doc.containsKey("sensorInterval")) {
                INTERVALO_SENSORES = doc["sensorInterval"];
            }
            if (doc.containsKey("publishInterval")) {
                awsClient.setNormalPublishInterval(doc["publishInterval"]);
            }
            if (doc.containsKey("maxPressure")) {
                ads1115.setMaxPressure(doc["maxPressure"]);
            }
            if (doc.containsKey("maxVoltage")) {
                ads1115.setMaxVoltage(doc["maxVoltage"]);
            }
            Serial.println("[MAIN] Configurações aplicadas com sucesso.");
        }
    } else {
        Serial.println("[MAIN] Usando configurações padrão de fábrica.");
    }
}

void setup()
{
    Serial.begin(115200);
    pinMode(LED_STATUS, OUTPUT);
    digitalWrite(LED_STATUS, HIGH);

    // 1. Pega o MAC Address único (64 bits)
    uint64_t chipid = ESP.getEfuseMac();
    char buf[13];
    sprintf(buf, "%04X%08X", (uint16_t)(chipid >> 32), (uint32_t)chipid);
    deviceMacID = String(buf);

    // Configuração dos eventos do botão (SOLID / POO)
    // Feito no início para garantir que o botão funcione mesmo durante o provisionamento
    userButton.begin();

    // Clique curto: Alterna página no display OLED
    userButton.setOnClick([]() {
        Serial.println("[BOTAO] Clique curto -> Alternando página do display");
        #if HAS_OLED
        showConfigMode = false; // Cancela modo temporário de MQTT se estiver ativo
        oledDisplay.toggleScreen();
        if (oledDisplay.getCurrentScreen() == SCREEN_CONFIG) {
            oledDisplay.showConfigUpdate(
                awsClient.getPublishInterval(),
                INTERVALO_SENSORES,
                ads1115.getMaxPressure(),
                ads1115.getMaxVoltage(),
                "CONFIG ATUAL"
            );
        }
        else {
            bool sensorFault = ads1115.isSensorFault(0);
            if (sensorFault) {
                oledDisplay.showStatus("Sem sensor");
            } else {
                oledDisplay.updateDisplay(1, ads1115.getPressure(0), ads1115.getADCValue(0));
            }
        }
        #endif
    });

    // Clique longo (>= 2.5s): Reseta credenciais WiFi e reinicia
    userButton.setOnLongPress([]() {
        Serial.println("[BOTAO] Clique longo (2.5s) -> Resetando credenciais WiFi...");
        #if HAS_OLED
        oledDisplay.showStatus("Reset WiFi");
        #endif
        netManager.resetWiFiCredentials();

        // Pisca o LED de status para dar feedback visual da ação de reset (antigo comportamento)
        for (int i = 0; i < 10; i++) {
            digitalWrite(LED_STATUS, !digitalRead(LED_STATUS));
            delay(150);
        }

        ESP.restart();
    });

    // Inicializa componentes
    initializeOLED();
    initializeStorage();

    loadSavedConfig(); // Carrega configurações salvas, se houver
    awsClient.setConfigCallback(onMqttConfigReceived); // Configura callback para receber atual
    
    initializeADS1115();

    netManager.begin();
    delay(5000);

    Serial.println("=== ESP32 Sensor de Pressão ===");
    Serial.println("ID do Dispositivo: " + deviceMacID);

    ProvisioningManager prov(storage, deviceMacID.c_str(), API_KEY, BACKEND_URL);

    // Fluxo de Provisionamento (se necessário)
    initializeProvisioningFlow(prov);

    // Conexão AWS (se já provisionado)
    initializeAWSConnection(prov);

    // A inicialização do botão e configuração de callbacks foi movida para o início do setup()

    digitalWrite(LED_STATUS, LOW);
}

void loop()
{
    userButton.loop();
    netManager.loop();

    if (!netManager.isConnected())
    {
        #if HAS_OLED
        if (oledDisplay.getCurrentScreen() != SCREEN_CONFIG && !showConfigMode)
        {
            oledDisplay.showStatus("Sem Rede");
        }
        #endif

        if (netManager.shouldResetOnNoConnection(120000))
        {
            #if HAS_OLED
            oledDisplay.showStatus("Resetando...");
            #endif
            ESP.restart();
        }
        return;
    }

    if (!awsClient.isConnected())
    {
        #if HAS_OLED
        oledDisplay.showStatus("Conectando AWS");
        #endif

        bool shouldContinue = awsClient.manageReconnect();
        if (!shouldContinue)
        {
            #if HAS_OLED
            oledDisplay.showStatus("Falha na Conexão");
            #endif

            Serial.println("Muitas tentativas de reconexão MQTT falharam, resetando ESP...");
            ESP.restart();
        }
    }

    ads1115.readAllChannels();

    unsigned long agora = millis();

    // Leitura e impressão de sensores a cada 1 segundo
    if (agora - ultimoTempo_Sensores >= INTERVALO_SENSORES)
    {
        ultimoTempo_Sensores = agora;
        bool sensorFaultDetected = ads1115.isSensorFault(0); // Verifica se o sensor do canal 0 está com falha

        for (int i = 0; i < 4; ++i)
        {
            if (i == 0)
            {
                Serial.print("Canal ");
                Serial.print(i);
                Serial.print(" | ADC: ");
                Serial.print(ads1115.getADCValue(i));
                Serial.print(" | Tensão: ");
                Serial.print(ads1115.getVoltage(i), 4);
                Serial.print("V | Pressão (raw): ");
                Serial.print(ads1115.getRawPressure(i), 3);
                Serial.print(" bar | Status : ");
                Serial.println(sensorFaultDetected ? "FALHA/DESCONECTADO" : "OK");
            }
        }

        // Atualiza o display OLED conforme a tela ativa
        #if HAS_OLED
        if (showConfigMode) {
            // Popup temporário de quando chegou nova config via MQTT (15s)
            if (millis() - configDisplayStartTime >= CONFIG_DISPLAY_DURATION) {
                showConfigMode = false; // Desliga o modo temporário
                oledDisplay.clear();    // Limpa a tela para a próxima pintura normal
            }
            // Durante o popup temporário, mantém a tela de aviso intacta
        } 
        else if (oledDisplay.getCurrentScreen() == SCREEN_CONFIG) {
            // Tela fixa de configurações ativas selecionada pelo operador via botão
            oledDisplay.showConfigUpdate(
                awsClient.getPublishInterval(),
                INTERVALO_SENSORES,
                ads1115.getMaxPressure(),
                ads1115.getMaxVoltage(),
                "CONFIG ATUAL"
            );
        }
        else {
            // Tela fixa de sensores (padrão)
            if (sensorFaultDetected)
            {
                oledDisplay.showStatus("Sem sensor");
            }
            else
            {
                oledDisplay.updateDisplay(1, ads1115.getPressure(0), ads1115.getADCValue(0));
            }
        }
        #endif
    }

    // Verifica se já se passaram 5 segundos e publica usando a classe AWSClient
    if (millis() - awsClient.getLastPublish() >= awsClient.getPublishInterval())
    {
        for (int i = 0; i < 4; ++i)
        {
            awsClient.publishMessage(i + 1, ads1115.getADCValue(i), ads1115.getPressure(i));
        }
    }

    // Mantém a conexão MQTT ativa
    awsClient.loop();
}

void initializeProvisioningFlow(ProvisioningManager &prov)
{
    if (!prov.isAlreadyProvisioned())
    {
        Serial.println("[Provisionamento] Credenciais não encontradas. Aguardando rede...");
        #if HAS_OLED
        oledDisplay.showStatus("Aguardando...");
        #endif

        // Loop até conectar (WiFiManager ou Ethernet)
        unsigned long startWait = millis();
        while (!netManager.isConnected())
        {
            netManager.loop();
            userButton.loop(); // Processa botão durante a espera!
            delay(10); // Reduzido de 100 para 10 para o debounce do botão funcionar melhor
            if (millis() - startWait > 60000)
            {
                Serial.println("[Provisionamento] Timeout aguardando rede.");
                break;
            }
        }

        if (netManager.isConnected())
        {
            Serial.println("[Provisionamento] Rede OK. Buscando certificados...");
            #if HAS_OLED
            oledDisplay.showStatus("Buscando cert");
            #endif
            if (prov.fetchCredentials(true))
            {
                Serial.println("[Provisionamento] Sucesso! Reiniciando para aplicar...");
                #if HAS_OLED
                oledDisplay.showStatus("Sucesso!");
                #endif
                delay(2000);
                ESP.restart();
            }
        }
    }
}

void initializeAWSConnection(ProvisioningManager &prov)
{
    if (prov.isAlreadyProvisioned())
    {
        // Lê os arquivos salvos na Flash
        String cert = storage.readFile(prov.getCertPath());
        String key = storage.readFile(prov.getPrivKeyPath());
        String endpoint = storage.readFile(prov.getEndpointPath());

        // Inicializa a AWS com os dados dinâmicos e o Root CA fixo
        awsClient.begin(deviceMacID, endpoint, cert, key, AWS_CERT_CA);

        if (netManager.isConnected())
        {
            awsClient.connectAWS();
            if (awsClient.isConnected())
            {
                Serial.println("✓ Sistema pronto para operar");
                #if HAS_OLED
                oledDisplay.showStatus("Pronto!");
                #endif
            }
            else
            {
                Serial.println("✗ Falha na inicialização do sistema (AWS)");
                #if HAS_OLED
                oledDisplay.showStatus("Erro AWS");
                #endif
            }
        }
        else
        {
            Serial.println("Rede não disponível — conexão AWS adiada");
            #if HAS_OLED
            oledDisplay.showStatus("Sem Rede");
            #endif
        }
    }
    else
    {
        Serial.println("[-] Sistema não provisionado e sem conexão para baixar certs.");
        #if HAS_OLED
        oledDisplay.showStatus("N Prov");
        #endif
    }
}

void initializeOLED()
{
    #if HAS_OLED
    Serial.println("[SETUP] Inicializando OLED...");
    if (!oledDisplay.begin(deviceMacID.c_str()))
    {
        Serial.println("[-] Falha ao inicializar OLED");
    }
    else
    {
        oledDisplay.showStatus("Inicializando");
    }
    #endif
}

void initializeStorage()
{
    if (!storage.begin())
    {
        Serial.println("[-] Erro crítico: Falha no Storage. Reiniciando...");
        delay(3000);
        ESP.restart();
    }
}

void initializeADS1115()
{
    if (!ads1115.begin())
    {
        Serial.println("[-] Erro crítico: Falha ao inicializar ADS1115. Reiniciando...");
        delay(3000);
        ESP.restart();
    }
}
