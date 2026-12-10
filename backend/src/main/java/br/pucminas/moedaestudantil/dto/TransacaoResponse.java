package br.pucminas.moedaestudantil.dto;

import br.pucminas.moedaestudantil.model.DocumentoResgate;
import br.pucminas.moedaestudantil.model.SituacaoResgate;
import br.pucminas.moedaestudantil.model.Transacao;
import br.pucminas.moedaestudantil.model.TransacaoEnvio;
import br.pucminas.moedaestudantil.model.TransacaoResgate;
import br.pucminas.moedaestudantil.model.Vantagem;

import java.time.LocalDateTime;
import java.util.List;

/** Linha do extrato. Campos que não se aplicam ao tipo da transação vêm nulos. */
public record TransacaoResponse(
        Long id,
        String tipo,
        LocalDateTime data,
        int valor,
        String alunoNome,
        // ENVIO
        String motivo,
        String professorNome,
        // RESGATE
        String vantagemNome,
        String empresaNome,
        String situacao,
        String situacaoDescricao,
        String cupomCodigo,
        String tipoDocumento,
        List<String> documentoDetalhes,
        LocalDateTime dataValidade,
        LocalDateTime dataUtilizacao,
        Boolean cupomUtilizado,
        Boolean cupomCancelado
) {

    public static TransacaoResponse from(Transacao t) {
        if (t instanceof TransacaoEnvio e) {
            return new TransacaoResponse(e.getId(), "ENVIO", e.getData(), e.getValor(), e.getAluno().getNome(),
                    e.getMotivo(), e.getProfessor().getNome(),
                    null, null, null, null, null, null, null, null, null, null, null);
        }
        TransacaoResgate r = (TransacaoResgate) t;
        Vantagem v = r.getVantagem();
        DocumentoResgate d = r.getDocumento();
        SituacaoResgate s = r.getSituacao();
        return new TransacaoResponse(r.getId(), "RESGATE", r.getData(), r.getValor(), r.getAluno().getNome(),
                null, null, v.getNome(), v.getEmpresa().getNome(),
                s != null ? s.name() : null, s != null ? s.getDescricao() : null,
                d != null ? d.getCodigo() : null, d != null ? d.tipoDocumento() : null,
                d != null ? d.detalhes() : List.of(), d != null ? d.getDataValidade() : null,
                r.getDataUtilizacao(),
                s == SituacaoResgate.CONFIRMADO, s == SituacaoResgate.CANCELADO);
    }
}
