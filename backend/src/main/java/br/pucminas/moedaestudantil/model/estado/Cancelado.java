package br.pucminas.moedaestudantil.model.estado;

import br.pucminas.moedaestudantil.model.SituacaoResgate;
import br.pucminas.moedaestudantil.model.TransacaoResgate;

import java.time.LocalDateTime;

/** Estado final: o resgate foi cancelado e as moedas devolvidas ao aluno. */
public class Cancelado extends EstadoResgateBase {

    @Override
    protected SituacaoResgate situacao() { return SituacaoResgate.CANCELADO; }

    @Override
    public SituacaoResgate confirmarUso(TransacaoResgate resgate, LocalDateTime agora) {
        throw recusar("Este cupom foi cancelado pelo aluno");
    }

    @Override
    public SituacaoResgate cancelar(TransacaoResgate resgate) {
        throw recusar("Este cupom já foi cancelado");
    }
}
