package br.pucminas.moedaestudantil.service.emissao;

import br.pucminas.moedaestudantil.model.Aluno;
import br.pucminas.moedaestudantil.model.CategoriaVantagem;
import br.pucminas.moedaestudantil.model.ComprovanteMensalidade;
import br.pucminas.moedaestudantil.model.DocumentoResgate;
import br.pucminas.moedaestudantil.model.TransacaoResgate;
import org.springframework.stereotype.Component;

@Component
public class EmissorComprovanteMensalidade extends EmissorDocumentoResgate {

    @Override
    public CategoriaVantagem categoria() { return CategoriaVantagem.MENSALIDADE; }

    @Override
    protected DocumentoResgate criarDocumento(TransacaoResgate resgate) {
        Aluno aluno = resgate.getAluno();
        String identificacao = "%s, CPF %s, %s, %s".formatted(aluno.getNome(), mascararCpf(aluno.getCpf()),
                aluno.getCurso(), aluno.getInstituicao().getNome());
        return new ComprovanteMensalidade(resgate.getVantagem().getValorBeneficio(), identificacao);
    }

    /** Mostra só os 5 últimos dígitos: ***.***.123-45. */
    private static String mascararCpf(String cpf) {
        if (cpf == null || cpf.length() != 11) return "***";
        return "***.***." + cpf.substring(6, 9) + "-" + cpf.substring(9);
    }
}
