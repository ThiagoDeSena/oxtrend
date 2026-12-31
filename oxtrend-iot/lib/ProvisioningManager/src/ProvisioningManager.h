#ifndef PROVISIONING_MANAGER_H
#define PROVISIONING_MANAGER_H

#include <Arduino.h>
#include <HTTPClient.h>
#include <ArduinoJson.h>
#include "StorageManager.h"

class ProvisioningManager {
public:
    // Recebe a instância do StorageManager e as credenciais de fábrica
    ProvisioningManager(StorageManager &storage, const char* serial, const char* apiKey, const char* baseUrl);

    // Verifica se os arquivos essenciais já existem na Flash
    bool isAlreadyProvisioned();

    // Executa a chamada HTTP para buscar os certificados
    // Retorna true se buscou e salvou com sucesso
    bool fetchCredentials(bool networkAvailable);

    // Getters para recuperar os caminhos dos arquivos
    const char* getCertPath() { return "/cert.pem"; }
    const char* getPrivKeyPath() { return "/private.key"; }
    const char* getEndpointPath() { return "/endpoint.txt"; }

private:
    StorageManager &_storage;
    const char* _serial;
    const char* _apiKey;
    const char* _baseUrl;

    // Auxiliar para salvar a resposta do JSON em arquivos separados
    bool saveCredentials(String jsonPayload);
};

#endif