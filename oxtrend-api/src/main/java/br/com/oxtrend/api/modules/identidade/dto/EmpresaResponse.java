package br.com.oxtrend.api.modules.identidade.dto;

import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.enums.SegmentoEmpresa;

import java.time.OffsetDateTime;
import java.util.UUID;

public record EmpresaResponse(
        UUID id,
        String nomeFantasia,
        String razaoSocial,
        String cnpj,
        SegmentoEmpresa segmento,
        boolean ativo,
        OffsetDateTime createdAt
) {
    public static EmpresaResponse from(Empresa empresa) {
        return new EmpresaResponse(
                empresa.getId(),
                empresa.getNomeFantasia(),
                empresa.getRazaoSocial(),
                empresa.getCnpj(),
                empresa.getSegmento(),
                empresa.isAtivo(),
                empresa.getCreatedAt()
        );
    }
}
