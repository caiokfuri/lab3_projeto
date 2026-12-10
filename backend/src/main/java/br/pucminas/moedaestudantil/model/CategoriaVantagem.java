package br.pucminas.moedaestudantil.model;

/** Categoria da vantagem; define qual documento de resgate é emitido (Factory Method, funcionalidade 2.4). */
public enum CategoriaVantagem {

    RESTAURANTE("Desconto em restaurante"),
    MENSALIDADE("Desconto em mensalidade"),
    PRODUTO("Aquisição de produto");

    private final String descricao;

    CategoriaVantagem(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() { return descricao; }
}
