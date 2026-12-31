#include "StorageManager.h"

StorageManager::StorageManager() {}

bool StorageManager::begin() {
    
    if (!LittleFS.begin(true)) {
        Serial.println("[-] Erro ao montar LittleFS");
        return false;
    }
    Serial.println("[+] LittleFS montado com sucesso");
    return true;
}

bool StorageManager::writeFile(const char* path, const char* content) {
    File file = LittleFS.open(path, "w");
    if (!file) {
        Serial.printf("[-] Falha ao abrir arquivo %s para escrita\n", path);
        return false;
    }
    
    if (file.print(content)) {
        file.close();
        return true;
    } else {
        Serial.println("[-] Falha ao escrever conteúdo");
        file.close();
        return false;
    }
}

String StorageManager::readFile(const char* path) {
    if (!LittleFS.exists(path)) {
        return String("");
    }

    File file = LittleFS.open(path, "r");
    if (!file || file.isDirectory()) {
        return String("");
    }

    String content = file.readString();
    file.close();
    return content;
}

bool StorageManager::exists(const char* path) {
    return LittleFS.exists(path);
}

bool StorageManager::removeFile(const char* path) {
    return LittleFS.remove(path);
}

void StorageManager::format() {
    Serial.println("[!] Formatando LittleFS...");
    LittleFS.format();
}