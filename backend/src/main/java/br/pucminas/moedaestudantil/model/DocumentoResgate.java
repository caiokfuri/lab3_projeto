package br.pucminas.moedaestudantil.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Documento emitido no resgate (produto do Factory Method, funcionalidade 2.4). As subclasses trazem as
 * informações de cada categoria; todas compartilham código, validade, vínculo com o resgate e o texto para
 * envio por e-mail. A tabela {@code cupom} é mantida, com a coluna {@code tipo} indicando a subclasse.
 */
@Entity
@Table(name = "cupom")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo", length = 20, columnDefinition = "varchar(20) default 'PRODUTO'")
public abstract class DocumentoResgate {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String codigo;

    @Column(name = "data_emissao", nullable = false)
    private LocalDateTime dataEmissao = LocalDateTime.now();

    /** Nula só em cupons anteriores à Release 3, até a {@code MigracaoLab05} preenchê-la. */
    @Column(name = "data_validade")
    private LocalDateTime dataValidade;

    @OneToOne(optional = false)
    @JoinColumn(name = "transacao_id", nullable = false, unique = true)
    private TransacaoResgate transacao;

    /** Nome do documento exibido ao aluno e à empresa (ex.: "Cupom de desconto"). */
    public abstract String tipoDocumento();

    /** Linhas com as informações específicas da categoria. */
    public abstract List<String> detalhes();

    /** Texto comum a todos os documentos, completado pelos detalhes de cada categoria. */
    public String conteudoParaEnvio() {
        StringBuilder texto = new StringBuilder()
                .append(tipoDocumento().toUpperCase()).append('\n')
                .append("Código: ").append(codigo).append('\n');
        detalhes().forEach(linha -> texto.append(linha).append('\n'));
        if (dataValidade != null) {
            texto.append("Válido até: ").append(DATA.format(dataValidade)).append('\n');
        }
        return texto.toString();
    }

    public void atribuirCodigo(String codigo) { this.codigo = codigo; }

    public void definirValidade(LocalDateTime dataValidade) { this.dataValidade = dataValidade; }

    /** Liga o documento ao resgate nos dois sentidos (ação da transição Solicitado → Aguardando utilização). */
    public void vincular(TransacaoResgate resgate) {
        this.transacao = resgate;
        resgate.setDocumento(this);
    }

    public boolean isVencido(LocalDateTime agora) {
        return dataValidade != null && agora.isAfter(dataValidade);
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public LocalDateTime getDataEmissao() { return dataEmissao; }
    public LocalDateTime getDataValidade() { return dataValidade; }
    public TransacaoResgate getTransacao() { return transacao; }
}
