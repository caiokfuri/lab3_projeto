package br.pucminas.moedaestudantil.model.estado;

import br.pucminas.moedaestudantil.model.SituacaoResgate;
import br.pucminas.moedaestudantil.model.TransacaoResgate;

import java.time.LocalDateTime;

/** O documento foi emitido e enviado; o aluno pode usá-lo na empresa ou cancelar o resgate. */
public class AguardandoUtilizacao extends EstadoResgateBase {

    @Override
    protected SituacaoResgate situacao() { return SituacaoResgate.AGUARDANDO_UTILIZACAO; }

    /** Dentro da validade registra o uso; fora dela, o resgate passa a Expirado. */
    @Override
    public SituacaoResgate confirmarUso(TransacaoResgate resgate, LocalDateTime agora) {
        if (resgate.getDocumento().isVencido(agora)) {
            return SituacaoResgate.EXPIRADO;
        }
        resgate.registrarUtilizacao(agora);
        return SituacaoResgate.CONFIRMADO;
    }

    /** Antes do uso: devolve as moedas ao aluno (a empresa é avisada pelo serviço). */
    @Override
    public SituacaoResgate cancelar(TransacaoResgate resgate) {
        resgate.getAluno().receberMoedas(resgate.getValor());
        return SituacaoResgate.CANCELADO;
    }

    @Override
    public SituacaoResgate expirar(TransacaoResgate resgate, LocalDateTime agora) {
        if (!resgate.getDocumento().isVencido(agora)) {
            throw recusar("Este cupom ainda está dentro da validade");
        }
        return SituacaoResgate.EXPIRADO;
    }
}
