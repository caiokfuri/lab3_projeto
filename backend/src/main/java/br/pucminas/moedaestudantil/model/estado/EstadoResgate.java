package br.pucminas.moedaestudantil.model.estado;

import br.pucminas.moedaestudantil.model.DocumentoResgate;
import br.pucminas.moedaestudantil.model.SituacaoResgate;
import br.pucminas.moedaestudantil.model.TransacaoResgate;

import java.time.LocalDateTime;

/**
 * Padrão State (funcionalidade 2.3): cada situação do resgate é uma classe que implementa esta interface.
 * Cada operação executa as ações da transição e devolve a nova situação; operações não permitidas na
 * situação atual lançam {@code RegraNegocioException} (HTTP 409).
 */
public interface EstadoResgate {

    /** Solicitado → Aguardando utilização: vincula o documento emitido ao resgate. */
    SituacaoResgate emitirCupom(TransacaoResgate resgate, DocumentoResgate documento);

    /** Aguardando utilização → Confirmado (ou Expirado, se o prazo já venceu). */
    SituacaoResgate confirmarUso(TransacaoResgate resgate, LocalDateTime agora);

    /** Solicitado / Aguardando utilização → Cancelado, com estorno das moedas. */
    SituacaoResgate cancelar(TransacaoResgate resgate);

    /** Aguardando utilização → Expirado, quando o prazo do documento venceu. */
    SituacaoResgate expirar(TransacaoResgate resgate, LocalDateTime agora);
}
