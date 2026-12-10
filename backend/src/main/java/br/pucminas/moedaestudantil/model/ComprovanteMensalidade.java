package br.pucminas.moedaestudantil.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.util.ArrayList;
import java.util.List;

/** Desconto em mensalidade: valor do benefício e identificação do aluno. */
@Entity
@DiscriminatorValue("MENSALIDADE")
public class ComprovanteMensalidade extends DocumentoResgate {

    @Column(name = "valor_beneficio", length = 50)
    private String valorBeneficio;

    @Column(name = "identificacao_aluno", length = 300)
    private String identificacaoAluno;

    protected ComprovanteMensalidade() {
    }

    public ComprovanteMensalidade(String valorBeneficio, String identificacaoAluno) {
        this.valorBeneficio = valorBeneficio;
        this.identificacaoAluno = identificacaoAluno;
    }

    @Override
    public String tipoDocumento() { return "Comprovante de benefício"; }

    @Override
    public List<String> detalhes() {
        List<String> linhas = new ArrayList<>();
        if (valorBeneficio != null) linhas.add("Valor do benefício: " + valorBeneficio);
        linhas.add("Aluno: " + identificacaoAluno);
        return linhas;
    }

    public String getValorBeneficio() { return valorBeneficio; }
    public String getIdentificacaoAluno() { return identificacaoAluno; }
}
