-- =========================================================================
-- MIGRATION V1: ARQUITETURA OXTREND v2.1 (SaaS Multi-Tenant IoT & IA)
-- Arquivo: src/main/resources/db/migration/V1__create_oxtrend_schema.sql
-- =========================================================================

-- -------------------------------------------------------------------------
-- 1. TABELAS ESTRUTURAIS E MULTI-TENANCY
-- -------------------------------------------------------------------------
CREATE TABLE empresa (
                         id UUID PRIMARY KEY,
                         nome_fantasia VARCHAR(150) NOT NULL,
                         razao_social VARCHAR(200) NOT NULL,
                         cnpj VARCHAR(14) NOT NULL UNIQUE,
                         segmento VARCHAR(30) NOT NULL,
                         ativo BOOLEAN NOT NULL DEFAULT TRUE,
                         created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                         updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                         CONSTRAINT chk_empresa_segmento CHECK (segmento IN ('HOSPITALAR', 'INDUSTRIAL', 'LABORATORIAL', 'OUTRO'))
);

CREATE TABLE setor (
                       id UUID PRIMARY KEY,
                       empresa_id UUID NOT NULL REFERENCES empresa(id),
                       nome VARCHAR(100) NOT NULL,
                       centro_de_custo VARCHAR(50),
                       ativo BOOLEAN NOT NULL DEFAULT TRUE,
                       created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                       updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_setor_empresa_ativo ON setor(empresa_id, ativo);

CREATE TABLE usuario (
                         id UUID PRIMARY KEY,
                         empresa_id UUID REFERENCES empresa(id),
                         setor_id UUID REFERENCES setor(id),
                         nome VARCHAR(150) NOT NULL,
                         email VARCHAR(255) NOT NULL UNIQUE,
                         telefone_e164 VARCHAR(16),
                         whatsapp_opt_in_em TIMESTAMPTZ,
                         senha_hash VARCHAR(255) NOT NULL,
                         role VARCHAR(30) NOT NULL DEFAULT 'OPERADOR',
                         recebe_alertas BOOLEAN NOT NULL DEFAULT FALSE,
                         precisa_trocar_senha BOOLEAN NOT NULL DEFAULT TRUE,
                         ativo BOOLEAN NOT NULL DEFAULT TRUE,
                         created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                         updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                         CONSTRAINT chk_usuario_role CHECK (role IN ('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')),
    -- Garante que apenas SUPER_ADMIN possa ter empresa_id nulo
                         CONSTRAINT chk_usuario_tenant_obrigatorio CHECK (
                             (role = 'SUPER_ADMIN' AND empresa_id IS NULL) OR
                             (role <> 'SUPER_ADMIN' AND empresa_id IS NOT NULL)
                             )
);

CREATE INDEX idx_usuario_empresa_ativo ON usuario(empresa_id, ativo);
CREATE INDEX idx_usuario_assinantes_alerta ON usuario(empresa_id, ativo, recebe_alertas);

-- -------------------------------------------------------------------------
-- 2. ATIVOS FÍSICOS E HARDWARE IOT
-- -------------------------------------------------------------------------
CREATE TABLE ponto_monitoramento (
                                     id UUID PRIMARY KEY,
                                     empresa_id UUID NOT NULL REFERENCES empresa(id),
                                     setor_id UUID NOT NULL REFERENCES setor(id),
                                     nome_identificacao VARCHAR(100) NOT NULL,
                                     localizacao_especifica VARCHAR(150),
                                     tipo_gas VARCHAR(40) NOT NULL,
                                     capacidade_nominal_litros NUMERIC(10,2) NOT NULL,
                                     pressao_trabalho_normal_bar NUMERIC(8,2) NOT NULL,
                                     pressao_alerta_bar NUMERIC(8,2) NOT NULL,
                                     pressao_critica_bar NUMERIC(8,2) NOT NULL,
                                     ativo BOOLEAN NOT NULL DEFAULT TRUE,
                                     created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     CONSTRAINT chk_ponto_tipo_gas CHECK (tipo_gas IN (
                                                                                       'OXIGENIO_MEDICINAL', 'OXIGENIO_INDUSTRIAL', 'ARGONIO',
                                                                                       'NITROGENIO', 'DIOXIDO_CARBONO', 'AR_COMPRIMIDO', 'MISTURA_SOLDA'
                                         )),
                                     CONSTRAINT chk_ponto_limiares_pressao CHECK (
                                         pressao_critica_bar > 0 AND
                                         pressao_alerta_bar > pressao_critica_bar AND
                                         pressao_trabalho_normal_bar > pressao_alerta_bar
                                         )
);

CREATE INDEX idx_ponto_empresa_setor ON ponto_monitoramento(empresa_id, setor_id, ativo);

CREATE TABLE troca_cilindro (
                                id UUID PRIMARY KEY,
                                empresa_id UUID NOT NULL REFERENCES empresa(id),
                                ponto_monitoramento_id UUID NOT NULL REFERENCES ponto_monitoramento(id),
                                trocado_por_usuario_id UUID REFERENCES usuario(id),
                                numero_serie_cilindro VARCHAR(50) NOT NULL,
                                fornecedor_gas VARCHAR(100),
                                data_validade_teste_hidrostatico DATE,
                                pressao_inicial_medida_bar NUMERIC(8,2) NOT NULL,
                                pressao_final_retirada_bar NUMERIC(8,2),
                                data_instalacao TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                data_retirada TIMESTAMPTZ,
                                observacoes TEXT,
                                created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_troca_ponto_data ON troca_cilindro(ponto_monitoramento_id, data_instalacao DESC);
CREATE INDEX idx_troca_numero_serie ON troca_cilindro(numero_serie_cilindro);

CREATE TABLE dispositivo (
                             id UUID PRIMARY KEY,
                             empresa_id UUID NOT NULL REFERENCES empresa(id),
                             ponto_monitoramento_id UUID UNIQUE REFERENCES ponto_monitoramento(id),
                             mac_address VARCHAR(17) NOT NULL UNIQUE,
                             versao_firmware VARCHAR(30),
                             status_conexao VARCHAR(20) NOT NULL DEFAULT 'OFFLINE',
                             ultima_comunicacao TIMESTAMPTZ,
                             ativo BOOLEAN NOT NULL DEFAULT TRUE,
                             created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                             updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                             CONSTRAINT chk_dispositivo_status CHECK (status_conexao IN ('ONLINE', 'OFFLINE', 'MANUTENCAO'))
);

CREATE INDEX idx_dispositivo_empresa_status ON dispositivo(empresa_id, status_conexao);

-- -------------------------------------------------------------------------
-- 3. SÉRIE TEMPORAL DE TELEMETRIA (ALTO VOLUME)
-- -------------------------------------------------------------------------
CREATE TABLE leitura_telemetria (
                                    id BIGSERIAL PRIMARY KEY,
                                    dispositivo_id UUID NOT NULL REFERENCES dispositivo(id),
                                    pressao_atual_bar NUMERIC(8,2) NOT NULL,
                                    nivel_calculado_pct NUMERIC(5,2) NOT NULL,
                                    temperatura_celsius NUMERIC(5,2),
                                    bateria_ou_tensao_volts NUMERIC(5,2),
                                    rssi_dbm SMALLINT,
                                    timestamp_leitura TIMESTAMPTZ NOT NULL,
                                    CONSTRAINT uq_telemetria_dispositivo_tempo UNIQUE (dispositivo_id, timestamp_leitura)
);

-- -------------------------------------------------------------------------
-- 4. GESTÃO DE INCIDENTES E NOTIFICAÇÕES
-- -------------------------------------------------------------------------
CREATE TABLE notificacao (
                             id UUID PRIMARY KEY,
                             empresa_id UUID NOT NULL REFERENCES empresa(id),
                             ponto_monitoramento_id UUID NOT NULL REFERENCES ponto_monitoramento(id),
                             titulo VARCHAR(150) NOT NULL,
                             mensagem VARCHAR(500) NOT NULL,
                             nivel_severidade VARCHAR(20) NOT NULL,
                             status_incidente VARCHAR(20) NOT NULL DEFAULT 'ABERTO',
                             pressao_no_momento_bar NUMERIC(8,2),
                             leitura_origem_em TIMESTAMPTZ,
                             reconhecido_por_usuario_id UUID REFERENCES usuario(id),
                             reconhecido_em TIMESTAMPTZ,
                             resolvido_por_usuario_id UUID REFERENCES usuario(id),
                             resolvido_em TIMESTAMPTZ,
                             created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                             CONSTRAINT chk_notificacao_severidade CHECK (nivel_severidade IN ('INFO', 'ALERTA', 'CRITICO')),
                             CONSTRAINT chk_notificacao_status CHECK (status_incidente IN ('ABERTO', 'RECONHECIDO', 'RESOLVIDO'))
);

CREATE INDEX idx_notificacao_painel_empresa ON notificacao(empresa_id, status_incidente, created_at DESC);
CREATE INDEX idx_notificacao_ponto_severidade ON notificacao(ponto_monitoramento_id, nivel_severidade);

CREATE TABLE notificacao_destinatario (
                                          id UUID PRIMARY KEY,
                                          notificacao_id UUID NOT NULL REFERENCES notificacao(id) ON DELETE CASCADE,
                                          usuario_id UUID NOT NULL REFERENCES usuario(id),
                                          canal VARCHAR(20) NOT NULL,
                                          status_entrega VARCHAR(20) NOT NULL DEFAULT 'PENDENTE',
                                          enviado_em TIMESTAMPTZ,
                                          lido_em TIMESTAMPTZ,
                                          erro_detalhe VARCHAR(255),
                                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                          CONSTRAINT chk_destinatario_canal CHECK (canal IN ('SISTEMA', 'EMAIL', 'WHATSAPP')),
                                          CONSTRAINT chk_destinatario_status CHECK (status_entrega IN ('PENDENTE', 'ENVIADO', 'LIDO', 'FALHOU')),
                                          CONSTRAINT uk_notificacao_usuario_canal UNIQUE (notificacao_id, usuario_id, canal)
);

CREATE INDEX idx_destinatario_inbox_usuario ON notificacao_destinatario(usuario_id, canal, status_entrega);