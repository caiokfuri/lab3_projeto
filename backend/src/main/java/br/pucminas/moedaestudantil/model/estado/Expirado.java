package br.pucminas.moedaestudantil.model.estado;

import br.pucminas.moedaestudantil.model.SituacaoResgate;
import br.pucminas.moedaestudantil.model.TransacaoResgate;

import java.time.LocalDateTime;

/** Estado final: o prazo do cupom terminou sem uso; as moedas não são devolvidas. */
public class Expirado extends EstadoResgateBase {

    @Override
    protected SituacaoResgate situacao() { return SituacaoResgate.EXPIRADO; }

    @Override
    public SituacaoResgate confirmarUso(TransacaoResgate resgate, LocalDateTime agora) {
        throw recusar("Este cupom expirou e não pode mais ser utilizado");
    }

    @Override
    public SituacaoResgate cancelar(TransacaoResgate resgate) {
        throw recusar("Cupom expirado não pode ser cancelado");
    }
}
