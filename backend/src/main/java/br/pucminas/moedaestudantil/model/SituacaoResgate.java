package br.pucminas.moedaestudantil.model;

import br.pucminas.moedaestudantil.model.estado.*;

/**
 * Situação persistida do resgate (coluna {@code transacao.situacao}). Cada valor aponta para o objeto de estado
 * (padrão State, funcionalidade 2.3) que decide quais operações são permitidas nessa situação.
 */
public enum SituacaoResgate {

    SOLICITADO("Solicitado", new Solicitado()),
    AGUARDANDO_UTILIZACAO("Aguardando utilização", new AguardandoUtilizacao()),
    CONFIRMADO("Utilizado", new Confirmado()),
    CANCELADO("Cancelado", new Cancelado()),
    EXPIRADO("Expirado", new Expirado());

    private final String descricao;
    private final EstadoResgate estado;

    SituacaoResgate(String descricao, EstadoResgate estado) {
        this.descricao = descricao;
        this.estado = estado;
    }

    public String getDescricao() { return descricao; }

    /** Objeto de estado (sem atributos, compartilhado) que implementa as regras desta situação. */
    public EstadoResgate estado() { return estado; }
}
