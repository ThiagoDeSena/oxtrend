#pragma once
#include <Arduino.h>
#include <functional>

/**
 * @brief Classe responsável pelo gerenciamento de botões físicos (POO e SOLID).
 * O pino do botão é injetado via construtor (vindo dos arquivos de configuração da placa).
 */
class ButtonHandler {
public:
    using Callback = std::function<void()>;

    /**
     * @param pin Pino recebido via configuração da placa (ex: BUTTON_RESET)
     * @param debounceMs Tempo de debounce em ms (padrão: 30ms)
     * @param longPressMs Tempo mínimo em ms para clique longo (padrão: 2500ms)
     */
    ButtonHandler(uint8_t pin, unsigned long debounceMs = 30, unsigned long longPressMs = 2500);

    void begin();
    void loop();

    void setOnClick(Callback cb);
    void setOnLongPress(Callback cb);

    void setLongPressDuration(unsigned long durationMs);
    void setDebounceDuration(unsigned long durationMs);

    bool isPressed() const;

private:
    uint8_t pin;
    unsigned long debounceMs;
    unsigned long longPressMs;

    Callback onClickCallback = nullptr;
    Callback onLongPressCallback = nullptr;

    bool lastReading = false;
    bool stableState = false;
    unsigned long lastDebounceTime = 0;
    unsigned long pressStartTime = 0;
    bool longPressTriggered = false;
};
