package br.pucminas.moedaestudantil.service.emissao;

import br.pucminas.moedaestudantil.model.CategoriaVantagem;
import br.pucminas.moedaestudantil.model.CupomRestaurante;
import br.pucminas.moedaestudantil.model.DocumentoResgate;
import br.pucminas.moedaestudantil.model.TransacaoResgate;
import br.pucminas.moedaestudantil.model.Vantagem;
import org.springframework.stereotype.Component;

@Component
public class EmissorCupomRestaurante extends EmissorDocumentoResgate {

    @Override
    public CategoriaVantagem categoria() { return CategoriaVantagem.RESTAURANTE; }

    @Override
    protected DocumentoResgate criarDocumento(TransacaoResgate resgate) {
        Vantagem vantagem = resgate.getVantagem();
        String instrucoes = vantagem.getInstrucoesUso() != null ? vantagem.getInstrucoesUso()
                : "Apresente este código no estabelecimento antes de pagar.";
        return new CupomRestaurante(vantagem.getValorBeneficio(), vantagem.getEmpresa().getNome(), instrucoes);
    }
}
