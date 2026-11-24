package br.com.oxtrend.api.modules.ativos.enums;

public enum TipoGas {
    OXIGENIO_MEDICINAL,
    OXIGENIO_INDUSTRIAL,
    ARGONIO,
    NITROGENIO,
    DIOXIDO_CARBONO,
    ACETILENO,
    AR_COMPRIMIDO,
    MISTURA_SOLDA,
    HEXAFLUORETO_ENXOFRE,
    HELIO,
    MIG_MAG_CARBONO, //Argônio + CO2 (Aços ao Carbono)
    MIG_MAG_INOX, //Argônio + O2 / CO2 em baixas porcentagens (Aços Inoxidáveis)
    TIG_ALUMINIO_ESPESSURAS, //Argônio + Hélio (Grandes Espessuras)
    OXI_COMBUSTIVEL //Oxigênio + Acetileno (Solda Oxiacetilênica)
}
