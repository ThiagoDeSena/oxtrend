#include "ButtonHandler.h"

ButtonHandler::ButtonHandler(uint8_t pin, unsigned long debounceMs, unsigned long longPressMs)
    : pin(pin),
      debounceMs(debounceMs),
      longPressMs(longPressMs)
{
}

void ButtonHandler::begin()
{
    // Configura o pino com resistor de pull-up interno
    pinMode(pin, INPUT_PULLUP);
    lastReading = isPressed();
    stableState = lastReading;
}

bool ButtonHandler::isPressed() const
{
    // Botão pressionado fecha com o GND (nível LOW)
    return (digitalRead(pin) == LOW);
}

void ButtonHandler::setOnClick(Callback cb)
{
    onClickCallback = cb;
}

void ButtonHandler::setOnLongPress(Callback cb)
{
    onLongPressCallback = cb;
}

void ButtonHandler::setLongPressDuration(unsigned long durationMs)
{
    longPressMs = durationMs;
}

void ButtonHandler::setDebounceDuration(unsigned long durationMs)
{
    debounceMs = durationMs;
}

void ButtonHandler::loop()
{
    bool currentReading = isPressed();

    // Se o estado instantâneo mudou, reinicia timer de debounce
    if (currentReading != lastReading)
    {
        lastDebounceTime = millis();
        lastReading = currentReading;
    }

    // Processa apenas quando a leitura ficar estável além do debounceMs
    if ((millis() - lastDebounceTime) >= debounceMs)
    {
        if (currentReading != stableState)
        {
            stableState = currentReading;

            if (stableState)
            {
                // Transição: acabou de ser pressionado
                pressStartTime = millis();
                longPressTriggered = false;
            }
            else
            {
                // Transição: acabou de ser solto
                if (!longPressTriggered)
                {
                    // Soltou antes do tempo de clique longo -> Dispara clique curto
                    if (onClickCallback)
                    {
                        onClickCallback();
                    }
                }
            }
        }
    }

    // Dispara clique longo imediatamente ao atingir longPressMs com botão ainda pressionado
    if (stableState && !longPressTriggered)
    {
        if ((millis() - pressStartTime) >= longPressMs)
        {
            longPressTriggered = true;
            if (onLongPressCallback)
            {
                onLongPressCallback();
            }
        }
    }
}
