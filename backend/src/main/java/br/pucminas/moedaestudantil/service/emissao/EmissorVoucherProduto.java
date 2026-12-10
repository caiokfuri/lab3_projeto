package br.pucminas.moedaestudantil.service.emissao;

import br.pucminas.moedaestudantil.model.CategoriaVantagem;
import br.pucminas.moedaestudantil.model.DocumentoResgate;
import br.pucminas.moedaestudantil.model.TransacaoResgate;
import br.pucminas.moedaestudantil.model.Vantagem;
import br.pucminas.moedaestudantil.model.VoucherProduto;
import org.springframework.stereotype.Component;

@Component
public class EmissorVoucherProduto extends EmissorDocumentoResgate {

    @Override
    public CategoriaVantagem categoria() { return CategoriaVantagem.PRODUTO; }

    @Override
    protected DocumentoResgate criarDocumento(TransacaoResgate resgate) {
        Vantagem vantagem = resgate.getVantagem();
        String retirada = vantagem.getInstrucoesUso() != null ? vantagem.getInstrucoesUso()
                : "Retire o produto com " + vantagem.getEmpresa().getNome() + " apresentando este código.";
        return new VoucherProduto(vantagem.getNome(), retirada);
    }
}
