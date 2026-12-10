# OxTrend — Monitoramento Inteligente de Gases sob Pressão (IoT + IA)

Plataforma SaaS Multi-Tenant de telemetria IoT e Inteligência Artificial para monitoramento contínuo de cilindros e redes de gases sob pressão, desenvolvida no contexto de pesquisa acadêmica **PIBITI/PIBIC 2026 — Instituto Federal do Ceará (IFCE)**.

Projetada inicialmente para **Oxigênio Medicinal** em ambientes hospitalares, a modelagem suporta nativamente múltiplos gases industriais e laboratoriais (`OXIGENIO_MEDICINAL`, `OXIGENIO_INDUSTRIAL`, `ARGONIO`, `NITROGENIO`, `DIOXIDO_CARBONO`, `ACETILENO`, `HEXAFLUORETO_ENXOFRE`, misturas MIG/MAG, TIG, entre outros).

---

## Arquitetura Geral do Ecossistema

O fluxo de dados de ponta a ponta segue 5 camadas desacopladas:

1. **Hardware / Firmware (Campo):** Placas **WT32-ETH01 / ESP32** coletam pressão (bar), temperatura, tensão/bateria e RSSI, publicando via MQTT no **AWS IoT Core**.
2. **Ingestão Cloud (AWS):** Função **AWS Lambda** (`oxtrend-iot/lambda/lambda_function.py`) persiste o pacote bruto no **Amazon DynamoDB** e encaminha via `HTTP POST` autenticado por API Key para o backend.
3. **Backend Principal (`oxtrend-api`):** API REST em **Java 21 + Spring Boot 4.1.2 + PostgreSQL 16**, responsável por Multi-Tenancy, RBAC, gestão de ativos, armazenamento da série temporal, motor de incidentes e exposição de datasets para IA.
4. **Motor de IA (Python):** Consome o dataset enriquecido (limiares + dados do cilindro atual + série temporal) via API Key para prever autonomia restante e detectar microvazamentos anômalos, devolvendo alertas preditivos ao backend.
5. **Frontend Web (`oxtrend-web` — próxima etapa):** Painel em **React + TypeScript + Vite** consumindo os endpoints REST documentados em OpenAPI 3.

---

## Estrutura do Monorepo

* `oxtrend-api/` — Backend Spring Boot (Java 21, Maven Wrapper, Flyway, testes unitários).
* `oxtrend-iot/lambda/` — Função AWS Lambda (Python 3.12) integrando AWS IoT Core, DynamoDB e OxTrend API.
* `docker-compose.yml` — Banco de dados **PostgreSQL 16** local exposto na porta `5435`.
* `.github/workflows/backend-ci.yml` — Pipeline de Integração Contínua (compilação e execução automática da suíte de testes).

---

## Decisões Arquiteturais do Backend (`oxtrend-api`)

* **Monólito Modular (*Package-by-Feature*) com dependência unidirecional:**
  `telemetria` → `alertas` → `ativos` → `identidade`
  *(A auto-resolução de alertas após troca de cilindro ocorre de forma desacoplada via `CilindroTrocadoEvent` e `@EventListener`, preservando zero ciclos entre módulos).*
* **Multi-Tenancy e RBAC rigorosos (Anti-IDOR):** Perfis `SUPER_ADMIN`, `ADMIN_EMPRESA` e `OPERADOR` (com isolamento adicional opcional por `setorId`). Todo `Service` força o `empresaId` do `TenantContext` para usuários de clientes.
* **Segurança Híbrida:**
  * **Rotas Web:** OAuth2 Resource Server com JWT assinado em **HS256** (`NimbusJwtEncoder`/`Decoder`), hash de senha **BCrypt** e bloqueio automático de primeiro acesso (`precisaTrocarSenha = true`).
  * **Rotas Machine-to-Machine (AWS Lambda e IA Python):** Cabeçalho `X-OxTrend-Api-Key` validado em tempo constante (`MessageDigest.isEqual`) via `IotApiKeyFilter`.
* **Persistência e Performance:** `spring.jpa.open-in-view: false`, `hibernate.ddl-auto: validate`, relacionamentos `FetchType.LAZY` com `@EntityGraph`, chave `BIGSERIAL` na tabela de alto volume `leitura_telemetria` e idempotência por índice único `(dispositivo_id, timestamp_leitura)`.
* **Migrations Versionadas (Flyway):** `V1__create_oxtrend_schema.sql` (9 tabelas de negócio) e `V2__sync_tipo_gas_check_constraint.sql` (14 tipos de gases).

---

## Como Executar Localmente

### Pré-requisitos
* **Java 21** (Temurin / OpenJDK)
* **Docker** e **Docker Compose**

### 1. Subir o PostgreSQL 16 (porta `5435`)
Na raiz do repositório (`oxtrend/`):

```bash
docker compose up -d
```

### 2. Rodar a API Spring Boot

```bash
cd oxtrend-api
./mvnw spring-boot:run
```

*(No Windows PowerShell, use `.\mvnw.cmd spring-boot:run` ou execute `OxtrendApiApplication.java` pelo IntelliJ).*

Na inicialização, o Flyway aplica automaticamente as migrations `V1` e `V2` e o `SuperAdminSeeder` cria o usuário administrador inicial (se ainda não existir).

### 3. Executar a suíte de testes unitários

```bash
cd oxtrend-api
./mvnw clean test
```

---

## Documentação Interativa (Swagger / OpenAPI 3)

Com a API em execução, acesse no navegador:

* **Swagger UI:** `http://localhost:8080/swagger-ui.html`
* **Especificação OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

### Credenciais Padrão de Desenvolvimento

* **SUPER_ADMIN inicial:** `admin@oxtrend.com.br` | Senha inicial: `OxTrend@2026!` *(exige troca obrigatória em `POST /api/v1/auth/trocar-senha` no primeiro acesso).*
* **API Key IoT/IA (dev):** `oxtrend-dev-iot-lambda-api-key-2026` *(enviada no header `X-OxTrend-Api-Key`).*

---

## Principais Grupos de Endpoints (`/api/v1`)

| Módulo | Rotas Principais | Autenticação |
| --- | --- | --- |
| **Autenticação** | `POST /auth/login`, `POST /auth/trocar-senha`, `GET /auth/me` | Pública (`/login`) / JWT |
| **Identidade** | `/empresas`, `/setores`, `/usuarios` | JWT (`SUPER_ADMIN`, `ADMIN_EMPRESA`) |
| **Ativos** | `/pontos-monitoramento`, `/dispositivos`, `/trocas-cilindro` | JWT |
| **Telemetria (Web)** | `GET /telemetria/dashboard`, `GET /telemetria/pontos/{id}/serie-temporal` | JWT |
| **Telemetria (AWS/IA)** | `POST /telemetria/ingestao`, `GET /telemetria/ia/pontos-ativos`, `GET /telemetria/ia/pontos/{id}/dataset` | `X-OxTrend-Api-Key` |
| **Alertas & Inbox** | `GET /alertas`, `PATCH /alertas/{id}/reconhecer`, `PATCH /alertas/{id}/resolver`, `/alertas/inbox/**` | JWT |
| **Alertas (IA)** | `POST /alertas/ia` | `X-OxTrend-Api-Key` |

---

## Variáveis de Ambiente (Deploy em Produção / Oracle Cloud)

Todas as configurações sensíveis possuem fallback local e devem ser sobrescritas em produção:

| Variável | Descrição | Recomendação em Produção (OCI) |
| --- | --- | --- |
| `DB_URL` | URL JDBC do PostgreSQL | Banco gerenciado ou container produtivo |
| `DB_USER` / `DB_PASS` | Credenciais do banco | Senha forte exclusiva |
| `SHOW_SQL` | Log de queries Hibernate | Definir como `false` (evita gargalo de I/O na telemetria) |
| `PORT` | Porta HTTP da API | `8080` |
| `JWT_SECRET` | Chave simétrica `HS256` (mín. 32 bytes) | Segredo aleatório de 64+ caracteres |
| `JWT_EXPIRATION_MINUTES` | Expiração do token | `480` (8 horas) |
| `IOT_API_KEY` | Chave Machine-to-Machine (Lambda + IA) | Token aleatório exclusivo |
| `CORS_ALLOWED_ORIGINS` | Origens permitidas (separadas por vírgula) | Domínio do frontend na Vercel |
| `BOOTSTRAP_SUPER_ADMIN_SENHA` | Senha inicial do seeder | Senha forte (ou `BOOTSTRAP_SUPER_ADMIN_ENABLED=false` após o 1º boot) |
| `IOT_OFFLINE_TIMEOUT_MINUTES` | Janela do job de heartbeat IoT | `5` minutos |
