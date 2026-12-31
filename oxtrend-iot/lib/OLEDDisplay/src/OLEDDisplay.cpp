#include "OLEDDisplay.h"

#if USE_TFT_DISPLAY

OLEDDisplay::OLEDDisplay()
    : display(), initialized(false), currentScreen(SCREEN_SENSORS)
{
}

bool OLEDDisplay::begin(const char *deviceMacID)
{
    display.init();
    display.setRotation(1);
    display.fillScreen(TFT_BLACK);

    display.setTextSize(2);
    display.setTextColor(TFT_WHITE, TFT_BLACK);
    display.setCursor(0, 0);

    deviceSerial = String(deviceMacID);

    display.println("INTERLIGAS iot");
    display.println("Inicializando...");
    delay(1000);

    initialized = true;
    return true;
}

#else

OLEDDisplay::OLEDDisplay(uint8_t sda, uint8_t scl)
    : display(SCREEN_WIDTH, SCREEN_HEIGHT, &Wire, -1), sdaPin(sda), sclPin(scl), initialized(false), currentScreen(SCREEN_SENSORS)
{
}

bool OLEDDisplay::begin(const char *deviceMacID)
{
    Wire.begin(sdaPin, sclPin);
    delay(100);

    if (!display.begin(SSD1306_SWITCHCAPVCC, 0x3C, false, false))
    {
        Serial.println("[-] Falha ao inicializar OLED display");
        return false;
    }

    delay(2000);
    display.clearDisplay();
    display.setTextSize(1);
    display.setTextColor(SSD1306_WHITE);
    display.setCursor(0, 0);

    deviceSerial = String(deviceMacID);

    display.println("INTERLIGAS iot");
    display.println("Inicializando...");
    display.display();
    delay(1000);

    initialized = true;
    return true;
}

#endif

void OLEDDisplay::updateDisplay(uint8_t sensorID, float pressureValue, uint16_t adcValue)
{
    if (!initialized)
        return;

#if USE_TFT_DISPLAY
    display.fillScreen(TFT_BLACK);
    display.setTextSize(2);
    display.setTextColor(TFT_WHITE, TFT_BLACK);

    // ===== Linha 1: Serial do dispositivo =====
    display.setCursor(0, 0);
    display.print("ID: ");
    display.println(deviceSerial);

    // ===== Separador (logo abaixo da linha 1, que ocupa ~16-18px) =====
    display.drawLine(0, 20, display.width(), 20, TFT_WHITE);

    // ===== Dados do sensor (espaçamento de 22px entre linhas) =====
    display.setCursor(0, 26);
    display.print("Sensor: ");
    display.println(sensorID);

    display.setCursor(0, 48);
    display.print("P: ");
    display.print(pressureValue, 2);
    display.println(" bar");

    display.setCursor(0, 70);
    display.print("ADC: ");
    display.println(adcValue);

    // ===== Status (mesmo tamanho 2 agora, com espaço extra antes) =====
    display.setCursor(0, 94);
    display.setTextColor(TFT_GREEN, TFT_BLACK);
    display.println("Connected");
#else
    display.clearDisplay();
    display.setTextSize(1);
    display.setTextColor(SSD1306_WHITE);

    // ===== Linha 1: Serial do dispositivo (sempre no topo) =====
    display.setCursor(0, 0);
    display.print("ID: ");
    display.println(deviceSerial);

    // ===== Linha 2: Separador =====
    display.drawLine(0, 10, SCREEN_WIDTH, 10, SSD1306_WHITE);

    // ===== Linhas 3-5: Dados do sensor =====
    display.setCursor(0, 14);
    display.print("Sensor: ");
    display.println(sensorID);

    display.setCursor(0, 24);
    display.print("Pressao: ");
    display.print(pressureValue, 2);
    display.println(" bar");

    display.setCursor(0, 34);
    display.print("ADC: ");
    display.println(adcValue);

    // ===== Linha 6: Status =====
    display.fillRect(0, 54, SCREEN_WIDTH, 10, SSD1306_WHITE);
    display.setTextColor(SSD1306_BLACK);
    display.setCursor(2, 54);
    display.setTextSize(1);
    display.println("Connected");
    display.setTextColor(SSD1306_WHITE);

    display.display();
#endif
}

void OLEDDisplay::showStatus(const char *statusMessage)
{
    if (!initialized)
        return;

#if USE_TFT_DISPLAY
    display.fillScreen(TFT_BLACK);
    display.setTextSize(2);
    display.setTextColor(TFT_WHITE, TFT_BLACK);

    // ===== Linha 1: Serial do dispositivo =====
    display.setCursor(0, 0);
    display.print("ID: ");
    display.println(deviceSerial);

    // ===== Separador =====
    display.drawLine(0, 20, display.width(), 20, TFT_WHITE);

    // ===== Mensagem de status (destaque, tamanho maior) =====
    display.setCursor(0, 50);
    display.setTextSize(3);
    display.setTextColor(TFT_YELLOW, TFT_BLACK);
    display.println(statusMessage);
#else
    display.clearDisplay();
    display.setTextSize(1);
    display.setTextColor(SSD1306_WHITE);

    // ===== Linha 1: Serial do dispositivo (sempre no topo) =====
    display.setCursor(0, 0);
    display.print("ID: ");
    display.println(deviceSerial);

    // ===== Separador =====
    display.drawLine(0, 10, SCREEN_WIDTH, 10, SSD1306_WHITE);

    // ===== Mensagem de status =====
    display.setCursor(6, 28);
    display.setTextSize(2);
    display.println(statusMessage);

    display.display();
#endif
}

void OLEDDisplay::clear()
{
    if (!initialized) return;

#if USE_TFT_DISPLAY
    display.fillScreen(TFT_BLACK);
#else
    display.clearDisplay();
    display.display();
#endif
}

void OLEDDisplay::setScreen(DisplayScreen screen)
{
    if (currentScreen != screen)
    {
        currentScreen = screen;
        clear();
    }
}

void OLEDDisplay::toggleScreen()
{
    setScreen(currentScreen == SCREEN_SENSORS ? SCREEN_CONFIG : SCREEN_SENSORS);
}

void OLEDDisplay::showConfigUpdate(long pubInterval, long sensInterval, float maxP, float maxV, const char *title)
{
    if (!initialized) return;

#if USE_TFT_DISPLAY
    display.fillScreen(TFT_BLACK);
    display.setTextSize(2);
    display.setTextColor(TFT_YELLOW, TFT_BLACK);

    // Cabeçalho
    display.setCursor(0, 0);
    display.println(title);
    display.drawLine(0, 20, display.width(), 20, TFT_WHITE);

    // Valores
    display.setTextColor(TFT_WHITE, TFT_BLACK);
    display.setCursor(0, 30);
    display.print("Pub: "); display.print(pubInterval / 1000); 
    display.println("s");

    display.setCursor(0, 52);
    display.print("Leitura: "); display.print(sensInterval / 1000); 
    display.println("s");

    display.setCursor(0, 74);
    display.print("Max P: "); display.print(maxP, 1); 
    display.println(" bar");

    display.setCursor(0, 96);
    display.print("Max V: "); display.print(maxV, 2); 
    display.println(" V");
#else
    display.clearDisplay();
    display.setTextSize(1);
    display.setTextColor(SSD1306_WHITE);

    // Cabeçalho
    display.setCursor(0, 0);
    display.println(title);
    display.drawLine(0, 10, SCREEN_WIDTH, 10, SSD1306_WHITE);

    // Valores
    display.setCursor(0, 14);
    display.print("Pub: "); display.print(pubInterval / 1000); 
    display.println("s");

    display.setCursor(0, 24);
    display.print("Leitura: "); display.print(sensInterval / 1000); 
    display.println("s");

    display.setCursor(0, 34);
    display.print("Max P: "); display.print(maxP, 1); 
    display.println(" bar");

    display.setCursor(0, 44);
    display.print("Max V: "); display.print(maxV, 2); 
    display.println(" V");

    display.display();
#endif
}

