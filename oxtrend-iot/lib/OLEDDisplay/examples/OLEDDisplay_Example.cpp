/*
 * Exemplo de uso da classe OLEDDisplay
 * 
 * Este arquivo demonstra como usar a classe OLEDDisplay em um projeto ESP32
 * com suporte condicional para dispositivos que possuem OLED.
 */

#include "config.h"
#include "OLEDDisplay.h"

// Global variable (em um projeto real, seria em main.cpp)
String deviceMacID = "A1B2C3D4E5F6";

#if HAS_OLED
OLEDDisplay oledDisplay(OLED_SDA, OLED_SCL);
#endif

void setup_example()
{
    #if HAS_OLED
    // Inicializa o OLED
    if (!oledDisplay.begin(deviceMacID.c_str()))
    {
        Serial.println("[-] Falha ao inicializar OLED");
        return;
    }
    Serial.println("[OK] OLED inicializado com sucesso");
    
    // Exibe mensagem de inicialização
    oledDisplay.showStatus("Inicializando");
    delay(2000);
    #endif
}

void exemplo_1_sensor_unico()
{
    /*
     * Exemplo 1: Mostrar um sensor único
     * Ideal para monitorar um canal específico do ADS1115
     */
    #if HAS_OLED
    float pressure = 1.234f;    // bar
    uint16_t adcValue = 2048;   // Valor bruto
    
    oledDisplay.updateDisplay(1, pressure, adcValue);
    #endif
}

void exemplo_4_sensores()
{
    /*
     * Exemplo 2: Mostrar todos os 4 sensores
     * Ideal para ter uma visão geral de todos os canais do ADS1115
     */
    #if HAS_OLED
    float pressures[4] = {1.23f, 1.45f, 0.98f, 2.10f};
    uint16_t adcValues[4] = {2048, 2345, 1998, 3120};
    
    oledDisplay.updateAllSensors(pressures, adcValues);
    #endif
}

void exemplo_mensagens_status()
{
    /*
     * Exemplo 3: Mostrar mensagens de status durante inicialização
     * Ideal para informar o estado do sistema ao usuário
     */
    #if HAS_OLED
    // Durante inicialização
    oledDisplay.showStatus("Iniciando...");
    delay(1000);
    
    // Aguardando rede
    oledDisplay.showStatus("Rede...");
    delay(2000);
    
    // Conectado
    oledDisplay.showStatus("OK!");
    delay(1000);
    #endif
}

void exemplo_loop_atualizacao()
{
    /*
     * Exemplo 4: Loop principal com atualização periódica
     * Simulação do que acontece em um projeto real
     */
    static unsigned long ultimoTempo = 0;
    static const unsigned long intervalo = 1000; // 1 segundo
    
    unsigned long agora = millis();
    
    if (agora - ultimoTempo >= intervalo)
    {
        ultimoTempo = agora;
        
        #if HAS_OLED
        // Simula leitura de sensor
        float pressao = random(100, 300) / 100.0f;  // 1.00 a 3.00 bar
        uint16_t adc = random(1000, 4000);          // 1000 a 4000
        
        // Atualiza o display
        oledDisplay.updateDisplay(1, pressao, adc);
        
        // Alternativa: mostrar todos os 4 sensores a cada 5 segundos
        static int contador = 0;
        if (++contador >= 5)
        {
            contador = 0;
            float all_pressures[4] = {1.1f, 1.2f, 1.3f, 1.4f};
            uint16_t all_adcs[4] = {2000, 2100, 2200, 2300};
            oledDisplay.updateAllSensors(all_pressures, all_adcs);
            delay(2000);  // Mostra por 2 segundos
        }
        #endif
    }
}

void exemplo_verificacao_inicializacao()
{
    /*
     * Exemplo 5: Verificar se o OLED foi inicializado
     * Útil para tratamento de erros
     */
    #if HAS_OLED
    if (oledDisplay.isInitialized())
    {
        Serial.println("✓ Display OLED está pronto");
        oledDisplay.showStatus("Pronto!");
    }
    else
    {
        Serial.println("✗ Display OLED não disponível");
        // Continua sem OLED (degradação graciosa)
    }
    #else
    Serial.println("i Este dispositivo não tem OLED (HAS_OLED=0)");
    #endif
}

void exemplo_em_main()
{
    /*
     * Exemplo 6: Integração com o código principal
     * Mostra como usar de forma elegante no main.cpp
     */
    
    // No setup():
    // #if HAS_OLED
    // if (!oledDisplay.begin(deviceMacID.c_str()))
    // {
    //     Serial.println("Erro ao inicializar OLED");
    // }
    // #endif
    
    // No loop():
    // #if HAS_OLED
    // oledDisplay.updateDisplay(sensorID, pressao, adcValue);
    // #endif
}

/*
 * Ciclos de teste recomendados:
 * 
 * 1. Ligar o dispositivo → showStatus("Inicializando")
 * 2. Conectar à rede → showStatus("Conectado!")
 * 3. Provisionar → showStatus("Provisionado")
 * 4. Iniciar leitura → updateDisplay() a cada 1s
 * 5. Mostrar todos os sensores → updateAllSensors() a cada 10s
 * 6. Erro de conexão → showStatus("Erro!")
 */
