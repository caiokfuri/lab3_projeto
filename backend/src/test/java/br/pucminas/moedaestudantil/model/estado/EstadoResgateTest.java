package br.pucminas.moedaestudantil.model.estado;

import br.pucminas.moedaestudantil.exception.RegraNegocioException;
import br.pucminas.moedaestudantil.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Transições permitidas e recusadas de cada estado do resgate (padrão State, funcionalidade 2.3). */
class EstadoResgateTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 9, 10, 0);

    private Aluno aluno;
    private TransacaoResgate resgate;

    @BeforeEach
    void novoResgate() {
        aluno = new Aluno();
        aluno.receberMoedas(100);
        Vantagem vantagem = new Vantagem();
        vantagem.setNome("Almoço");
        vantagem.setCustoMoedas(30);
        resgate = aluno.resgatarVantagem(vantagem);
    }

    private void emitir(LocalDateTime validade) {
        VoucherProduto documento = new VoucherProduto("Almoço", "Retirar no balcão");
        documento.atribuirCodigo("ABCD-2345");
        documento.definirValidade(validade);
        resgate.emitirCupom(documento);
    }

    private static void assertRecusa(Runnable operacao, String mensagem) {
        assertThatThrownBy(operacao::run)
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage(mensagem)
                .extracting("status").isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void resgateNovoEstaSolicitadoComMoedasDebitadas() {
        assertThat(resgate.getSituacao()).isEqualTo(SituacaoResgate.SOLICITADO);
        assertThat(aluno.getSaldoMoedas()).isEqualTo(70);
    }

    @Test
    void emitirCupomVinculaODocumentoEAguardaUtilizacao() {
        emitir(AGORA.plusDays(30));

        assertThat(resgate.getSituacao()).isEqualTo(SituacaoResgate.AGUARDANDO_UTILIZACAO);
        assertThat(resgate.getDocumento().getTransacao()).isSameAs(resgate);
        assertRecusa(() -> emitir(AGORA.plusDays(30)), "O documento deste resgate já foi emitido");
    }

    @Test
    void solicitadoNaoPodeSerConfirmadoMasPodeSerCanceladoComEstorno() {
        assertRecusa(() -> resgate.confirmarUso(AGORA),
                "Este cupom não pode ser utilizado: o resgate está \"solicitado\"");

        resgate.cancelar();
        assertThat(resgate.getSituacao()).isEqualTo(SituacaoResgate.CANCELADO);
        assertThat(aluno.getSaldoMoedas()).isEqualTo(100);
    }

    @Test
    void confirmarDentroDaValidadeRegistraOUso() {
        emitir(AGORA.plusDays(30));

        resgate.confirmarUso(AGORA);

        assertThat(resgate.getSituacao()).isEqualTo(SituacaoResgate.CONFIRMADO);
        assertThat(resgate.getDataUtilizacao()).isEqualTo(AGORA);
    }

    @Test
    void confirmadoEhFinal() {
        emitir(AGORA.plusDays(30));
        resgate.confirmarUso(AGORA);

        assertRecusa(() -> resgate.confirmarUso(AGORA), "Este cupom já foi utilizado");
        assertRecusa(resgate::cancelar, "Cupom já utilizado não pode ser cancelado");
        assertRecusa(() -> resgate.expirar(AGORA.plusYears(1)), "Este resgate não pode expirar: ele está \"utilizado\"");
        assertThat(aluno.getSaldoMoedas()).isEqualTo(70);
    }

    @Test
    void cancelarAntesDoUsoDevolveAsMoedasECanceladoEhFinal() {
        emitir(AGORA.plusDays(30));

        resgate.cancelar();

        assertThat(resgate.getSituacao()).isEqualTo(SituacaoResgate.CANCELADO);
        assertThat(aluno.getSaldoMoedas()).isEqualTo(100);
        assertRecusa(() -> resgate.confirmarUso(AGORA), "Este cupom foi cancelado pelo aluno");
        assertRecusa(resgate::cancelar, "Este cupom já foi cancelado");
        assertThat(aluno.getSaldoMoedas()).isEqualTo(100);
    }

    @Test
    void confirmarForaDaValidadeLevaAExpirado() {
        emitir(AGORA.minusDays(1));

        resgate.confirmarUso(AGORA);

        assertThat(resgate.getSituacao()).isEqualTo(SituacaoResgate.EXPIRADO);
        assertThat(resgate.getDataUtilizacao()).isNull();
    }

    @Test
    void expirarSoQuandoOPrazoVenceuESemDevolverMoedas() {
        emitir(AGORA.plusDays(30));
        assertRecusa(() -> resgate.expirar(AGORA), "Este cupom ainda está dentro da validade");

        resgate.expirar(AGORA.plusDays(31));

        assertThat(resgate.getSituacao()).isEqualTo(SituacaoResgate.EXPIRADO);
        assertThat(aluno.getSaldoMoedas()).isEqualTo(70);
        assertRecusa(() -> resgate.confirmarUso(AGORA), "Este cupom expirou e não pode mais ser utilizado");
        assertRecusa(resgate::cancelar, "Cupom expirado não pode ser cancelado");
    }
}
