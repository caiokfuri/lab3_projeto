package br.pucminas.moedaestudantil.model.estado;

import br.pucminas.moedaestudantil.model.DocumentoResgate;
import br.pucminas.moedaestudantil.model.SituacaoResgate;
import br.pucminas.moedaestudantil.model.TransacaoResgate;

/** O aluno solicitou a vantagem e as moedas já foram debitadas; falta emitir o documento. */
public class Solicitado extends EstadoResgateBase {

    @Override
    protected SituacaoResgate situacao() { return SituacaoResgate.SOLICITADO; }

    @Override
    public SituacaoResgate emitirCupom(TransacaoResgate resgate, DocumentoResgate documento) {
        documento.vincular(resgate);
        return SituacaoResgate.AGUARDANDO_UTILIZACAO;
    }

    /** Falha na emissão ou desistência antes do envio: devolve as moedas. */
    @Override
    public SituacaoResgate cancelar(TransacaoResgate resgate) {
        resgate.getAluno().receberMoedas(resgate.getValor());
        return SituacaoResgate.CANCELADO;
    }
}
