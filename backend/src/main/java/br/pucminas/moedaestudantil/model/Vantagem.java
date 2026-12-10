package br.pucminas.moedaestudantil.model;

import jakarta.persistence.*;

@Entity
@Table(name = "vantagem")
public class Vantagem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false, length = 500)
    private String descricao;

    /** Carregada só quando a imagem é pedida; trocar a foto apaga a anterior. */
    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "foto_id")
    private Foto foto;

    @Column(name = "custo_moedas", nullable = false)
    private int custoMoedas;

    /** O default permite criar a coluna no PostgreSQL da nuvem, que já tem vantagens cadastradas. */
    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean ativa = true;

    /** Define o documento emitido no resgate. O default cobre as vantagens anteriores à Release 3. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20) default 'PRODUTO'")
    private CategoriaVantagem categoria = CategoriaVantagem.PRODUTO;

    /** Ex.: "15%" ou "R$ 200,00" (restaurante e mensalidade). */
    @Column(name = "valor_beneficio", length = 50)
    private String valorBeneficio;

    /** Como usar o desconto ou retirar o produto. */
    @Column(name = "instrucoes_uso", length = 300)
    private String instrucoesUso;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id", nullable = false)
    private EmpresaParceira empresa;

    /** Endereço público da foto ({@code GET /api/fotos/{id}}), ou {@code null} se não houver. */
    public String getFotoUrl() {
        return foto == null ? null : "/api/fotos/" + foto.getId();
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public Foto getFoto() { return foto; }
    public void setFoto(Foto foto) { this.foto = foto; }
    public int getCustoMoedas() { return custoMoedas; }
    public void setCustoMoedas(int custoMoedas) { this.custoMoedas = custoMoedas; }
    public boolean isAtiva() { return ativa; }
    public void setAtiva(boolean ativa) { this.ativa = ativa; }
    public CategoriaVantagem getCategoria() { return categoria; }
    public void setCategoria(CategoriaVantagem categoria) { this.categoria = categoria; }
    public String getValorBeneficio() { return valorBeneficio; }
    public void setValorBeneficio(String valorBeneficio) { this.valorBeneficio = valorBeneficio; }
    public String getInstrucoesUso() { return instrucoesUso; }
    public void setInstrucoesUso(String instrucoesUso) { this.instrucoesUso = instrucoesUso; }
    public EmpresaParceira getEmpresa() { return empresa; }
    public void setEmpresa(EmpresaParceira empresa) { this.empresa = empresa; }
}
