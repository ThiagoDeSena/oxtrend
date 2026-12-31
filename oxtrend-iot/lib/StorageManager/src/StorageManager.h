#ifndef STORAGE_MANAGER_H
#define STORAGE_MANAGER_H

#include <Arduino.h>
#include <LittleFS.h>
#include <ArduinoJson.h>

class StorageManager {
public:
    StorageManager();
    
    // Inicializa o sistema de arquivos. Retorna false se houver falha física.
    bool begin();

    // Salva uma string em um arquivo específico
    bool writeFile(const char* path, const char* content);

    // Lê o conteúdo de um arquivo
    String readFile(const char* path);

    // Verifica se um arquivo existe (ex: para saber se já está provisionado)
    bool exists(const char* path);

    // Remove arquivos (útil para reset de fábrica)
    bool removeFile(const char* path);

    // Limpa todos os dados de configuração
    void format();
};

#endif