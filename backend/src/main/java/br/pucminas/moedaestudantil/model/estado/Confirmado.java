package br.pucminas.moedaestudantil.model.estado;

import br.pucminas.moedaestudantil.model.SituacaoResgate;
import br.pucminas.moedaestudantil.model.TransacaoResgate;

import java.time.LocalDateTime;

/** Estado final: a empresa confirmou o uso do cupom. */
public class Confirmado extends EstadoResgateBase {

    @Override
    protected SituacaoResgate situacao() { return SituacaoResgate.CONFIRMADO; }

    @Override
    public SituacaoResgate confirmarUso(TransacaoResgate resgate, LocalDateTime agora) {
        throw recusar("Este cupom já foi utilizado");
    }

    @Override
    public SituacaoResgate cancelar(TransacaoResgate resgate) {
        throw recusar("Cupom já utilizado não pode ser cancelado");
    }
}
