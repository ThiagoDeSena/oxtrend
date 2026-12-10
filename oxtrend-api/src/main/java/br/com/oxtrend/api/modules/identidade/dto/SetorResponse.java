package br.com.oxtrend.api.modules.identidade.dto;

import br.com.oxtrend.api.modules.identidade.entity.Setor;

import java.util.UUID;

public record SetorResponse(
        UUID id,
        UUID empresaId,
        String nome,
        String centroDeCusto,
        boolean ativo
) {
    public static SetorResponse from(Setor setor) {
        return new SetorResponse(
                setor.getId(),
                setor.getEmpresa().getId(),
                setor.getNome(),
                setor.getCentroDeCusto(),
                setor.isAtivo()
        );
    }
}
