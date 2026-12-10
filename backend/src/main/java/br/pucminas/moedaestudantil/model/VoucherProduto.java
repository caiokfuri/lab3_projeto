package br.pucminas.moedaestudantil.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Aquisição de produto: identificação do produto e instruções de retirada na empresa parceira.
 * Também representa os cupons anteriores à Release 3 (coluna {@code tipo} preenchida com o default).
 */
@Entity
@DiscriminatorValue("PRODUTO")
public class VoucherProduto extends DocumentoResgate {

    @Column(length = 100)
    private String produto;

    @Column(name = "instrucoes_retirada", length = 300)
    private String instrucoesRetirada;

    protected VoucherProduto() {
    }

    public VoucherProduto(String produto, String instrucoesRetirada) {
        this.produto = produto;
        this.instrucoesRetirada = instrucoesRetirada;
    }

    @Override
    public String tipoDocumento() { return "Voucher de retirada"; }

    @Override
    public List<String> detalhes() {
        List<String> linhas = new ArrayList<>();
        if (produto != null) linhas.add("Produto: " + produto);
        if (instrucoesRetirada != null) linhas.add("Retirada: " + instrucoesRetirada);
        return linhas;
    }

    public String getProduto() { return produto; }
    public String getInstrucoesRetirada() { return instrucoesRetirada; }
}
