package br.pucminas.moedaestudantil.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Aluno troca moedas por uma vantagem. É o contexto do padrão State (funcionalidade 2.3): guarda a situação
 * atual e delega cada operação ao objeto de estado correspondente, que devolve a próxima situação.
 */
@Entity
@DiscriminatorValue("RESGATE")
public class TransacaoResgate extends Transacao {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vantagem_id")
    private Vantagem vantagem;

    @OneToOne(mappedBy = "transacao", cascade = CascadeType.ALL)
    private DocumentoResgate documento;

    /** Nula nas linhas de envio (mesma tabela); preenchida para resgates antigos por {@code MigracaoLab05}. */
    @Enumerated(EnumType.STRING)
    @Column(length = 25)
    private SituacaoResgate situacao = SituacaoResgate.SOLICITADO;

    @Column(name = "data_utilizacao")
    private LocalDateTime dataUtilizacao;

    public void emitirCupom(DocumentoResgate documento) {
        situacao = situacao.estado().emitirCupom(this, documento);
    }

    public void confirmarUso(LocalDateTime agora) {
        situacao = situacao.estado().confirmarUso(this, agora);
    }

    public void cancelar() {
        situacao = situacao.estado().cancelar(this);
    }

    public void expirar(LocalDateTime agora) {
        situacao = situacao.estado().expirar(this, agora);
    }

    /** Ação da transição Aguardando utilização → Confirmado. */
    public void registrarUtilizacao(LocalDateTime agora) {
        this.dataUtilizacao = agora;
    }

    public Vantagem getVantagem() { return vantagem; }
    public void setVantagem(Vantagem vantagem) { this.vantagem = vantagem; }
    public DocumentoResgate getDocumento() { return documento; }
    void setDocumento(DocumentoResgate documento) { this.documento = documento; }
    public SituacaoResgate getSituacao() { return situacao; }
    public LocalDateTime getDataUtilizacao() { return dataUtilizacao; }
}
