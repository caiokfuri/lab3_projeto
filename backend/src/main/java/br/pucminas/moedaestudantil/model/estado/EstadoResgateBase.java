package br.pucminas.moedaestudantil.model.estado;

import br.pucminas.moedaestudantil.exception.RegraNegocioException;
import br.pucminas.moedaestudantil.model.DocumentoResgate;
import br.pucminas.moedaestudantil.model.SituacaoResgate;
import br.pucminas.moedaestudantil.model.TransacaoResgate;

import java.time.LocalDateTime;

/**
 * Recusa todas as operações por padrão. Cada estado concreto sobrescreve só as transições que permite,
 * de modo que uma transição proibida (ex.: Confirmado → Solicitado) simplesmente não existe no código.
 */
public abstract class EstadoResgateBase implements EstadoResgate {

    /** Situação representada por este estado, usada nas mensagens de recusa. */
    protected abstract SituacaoResgate situacao();

    @Override
    public SituacaoResgate emitirCupom(TransacaoResgate resgate, DocumentoResgate documento) {
        throw recusar("O documento deste resgate já foi emitido");
    }

    @Override
    public SituacaoResgate confirmarUso(TransacaoResgate resgate, LocalDateTime agora) {
        throw recusar("Este cupom não pode ser utilizado: o resgate está " + descricao());
    }

    @Override
    public SituacaoResgate cancelar(TransacaoResgate resgate) {
        throw recusar("Este resgate não pode ser cancelado: ele está " + descricao());
    }

    @Override
    public SituacaoResgate expirar(TransacaoResgate resgate, LocalDateTime agora) {
        throw recusar("Este resgate não pode expirar: ele está " + descricao());
    }

    protected static RegraNegocioException recusar(String mensagem) {
        return RegraNegocioException.conflito("codigo", mensagem);
    }

    private String descricao() {
        return "\"" + situacao().getDescricao().toLowerCase() + "\"";
    }
}
