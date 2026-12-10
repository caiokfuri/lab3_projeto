package br.pucminas.moedaestudantil.service.emissao;

import br.pucminas.moedaestudantil.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Cada categoria gera o seu documento pelo catálogo, sem condicional (Factory Method, funcionalidade 2.4). */
class EmissoresTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 9, 10, 0);

    private final CatalogoEmissores catalogo = new CatalogoEmissores(List.of(
            new EmissorCupomRestaurante(), new EmissorComprovanteMensalidade(), new EmissorVoucherProduto()));

    private Vantagem vantagem;
    private TransacaoResgate resgate;

    @BeforeEach
    void setUp() {
        EmpresaParceira empresa = new EmpresaParceira();
        empresa.setNome("Cantina Central");
        vantagem = new Vantagem();
        vantagem.setNome("Almoço executivo");
        vantagem.setCustoMoedas(10);
        empresa.cadastrarVantagem(vantagem);

        Aluno aluno = new Aluno();
        aluno.setNome("Maria Souza");
        aluno.setCpf("52998224725");
        aluno.setCurso("Engenharia de Software");
        aluno.setInstituicao(new InstituicaoEnsino("PUC Minas"));
        aluno.receberMoedas(50);
        resgate = aluno.resgatarVantagem(vantagem);
    }

    private DocumentoResgate emitir(CategoriaVantagem categoria) {
        vantagem.setCategoria(categoria);
        return catalogo.emissorPara(categoria).emitir(resgate, AGORA);
    }

    @Test
    void restauranteGeraCupomDeDescontoComDescontoEInstrucoes() {
        vantagem.setValorBeneficio("15%");
        vantagem.setInstrucoesUso("Válido de segunda a sexta");

        DocumentoResgate documento = emitir(CategoriaVantagem.RESTAURANTE);

        assertThat(documento).isInstanceOf(CupomRestaurante.class);
        assertThat(documento.tipoDocumento()).isEqualTo("Cupom de desconto");
        assertThat(documento.detalhes()).containsExactly("Desconto: 15%", "Estabelecimento: Cantina Central",
                "Como usar: Válido de segunda a sexta");
    }

    @Test
    void mensalidadeGeraComprovanteComValorEIdentificacaoDoAluno() {
        vantagem.setValorBeneficio("R$ 200,00");

        DocumentoResgate documento = emitir(CategoriaVantagem.MENSALIDADE);

        assertThat(documento).isInstanceOf(ComprovanteMensalidade.class);
        assertThat(documento.tipoDocumento()).isEqualTo("Comprovante de benefício");
        assertThat(documento.detalhes()).containsExactly("Valor do benefício: R$ 200,00",
                "Aluno: Maria Souza, CPF ***.***.247-25, Engenharia de Software, PUC Minas");
    }

    @Test
    void produtoGeraVoucherComProdutoERetirada() {
        DocumentoResgate documento = emitir(CategoriaVantagem.PRODUTO);

        assertThat(documento).isInstanceOf(VoucherProduto.class);
        assertThat(documento.tipoDocumento()).isEqualTo("Voucher de retirada");
        assertThat(documento.detalhes()).containsExactly("Produto: Almoço executivo",
                "Retirada: Retire o produto com Cantina Central apresentando este código.");
    }

    @Test
    void todosCompartilhamCodigoValidadeEConteudoParaEnvio() {
        for (CategoriaVantagem categoria : CategoriaVantagem.values()) {
            DocumentoResgate documento = emitir(categoria);

            assertThat(documento.getCodigo()).matches("[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}");
            assertThat(documento.getDataValidade())
                    .isEqualTo(AGORA.plusDays(EmissorDocumentoResgate.VALIDADE_DIAS));
            assertThat(documento.conteudoParaEnvio())
                    .startsWith(documento.tipoDocumento().toUpperCase())
                    .contains("Código: " + documento.getCodigo())
                    .contains("Válido até: 08/01/2027");
        }
    }

    @Test
    void catalogoRecusaDoisEmissoresParaAMesmaCategoria() {
        assertThatThrownBy(() -> new CatalogoEmissores(List.of(new EmissorVoucherProduto(), new EmissorVoucherProduto())))
                .isInstanceOf(IllegalStateException.class);
    }
}
