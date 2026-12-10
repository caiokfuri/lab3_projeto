package br.pucminas.moedaestudantil.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.util.ArrayList;
import java.util.List;

/** Desconto em restaurante: percentual ou valor do desconto e instruções de uso no estabelecimento. */
@Entity
@DiscriminatorValue("RESTAURANTE")
public class CupomRestaurante extends DocumentoResgate {

    @Column(length = 50)
    private String desconto;

    @Column(name = "estabelecimento", length = 255)
    private String estabelecimento;

    @Column(name = "instrucoes", length = 300)
    private String instrucoes;

    protected CupomRestaurante() {
    }

    public CupomRestaurante(String desconto, String estabelecimento, String instrucoes) {
        this.desconto = desconto;
        this.estabelecimento = estabelecimento;
        this.instrucoes = instrucoes;
    }

    @Override
    public String tipoDocumento() { return "Cupom de desconto"; }

    @Override
    public List<String> detalhes() {
        List<String> linhas = new ArrayList<>();
        if (desconto != null) linhas.add("Desconto: " + desconto);
        linhas.add("Estabelecimento: " + estabelecimento);
        if (instrucoes != null) linhas.add("Como usar: " + instrucoes);
        return linhas;
    }

    public String getDesconto() { return desconto; }
    public String getEstabelecimento() { return estabelecimento; }
    public String getInstrucoes() { return instrucoes; }
}
