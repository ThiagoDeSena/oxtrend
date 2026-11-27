ALTER TABLE ponto_monitoramento
    DROP CONSTRAINT chk_ponto_tipo_gas;

ALTER TABLE ponto_monitoramento
    ADD CONSTRAINT chk_ponto_tipo_gas CHECK ( tipo_gas IN(
       'OXIGENIO_MEDICINAL',
       'OXIGENIO_INDUSTRIAL',
       'ARGONIO',
       'NITROGENIO',
       'DIOXIDO_CARBONO',
       'ACETILENO',
       'AR_COMPRIMIDO',
       'MISTURA_SOLDA',
       'HEXAFLUORETO_ENXOFRE',
       'HELIO',
       'MIG_MAG_CARBONO',
       'MIG_MAG_INOX',
       'TIG_ALUMINIO_ESPESSURAS',
       'OXI_COMBUSTIVEL'
    ));