package br.pucminas.moedaestudantil.dto;

import br.pucminas.moedaestudantil.model.Vantagem;

public record VantagemResponse(
        Long id,
        String nome,
        String descricao,
        String fotoUrl,
        int custoMoedas,
        boolean ativa,
        String categoria,
        String categoriaDescricao,
        String valorBeneficio,
        String instrucoesUso,
        Long empresaId,
        String empresaNome
) {

    public static VantagemResponse from(Vantagem v) {
        return new VantagemResponse(v.getId(), v.getNome(), v.getDescricao(), v.getFotoUrl(), v.getCustoMoedas(),
                v.isAtiva(), v.getCategoria().name(), v.getCategoria().getDescricao(), v.getValorBeneficio(),
                v.getInstrucoesUso(), v.getEmpresa().getId(), v.getEmpresa().getNome());
    }
}
