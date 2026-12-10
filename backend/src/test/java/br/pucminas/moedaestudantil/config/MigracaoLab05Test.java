package br.pucminas.moedaestudantil.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Simula um banco anterior à Release 3 (como o PostgreSQL da Render): cupons com as colunas
 * utilizado/cancelado, resgates sem situação e cupons sem validade.
 */
@SpringBootTest
@DirtiesContext
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:migracao;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class MigracaoLab05Test {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MigracaoLab05 migracao;

    @Test
    void converteCuponsAntigosEmSituacaoDoResgate() throws Exception {
        jdbc.execute("alter table cupom add column utilizado boolean default false not null");
        jdbc.execute("alter table cupom add column cancelado boolean default false not null");

        long alunoId = 9001;
        jdbc.update("insert into usuario (id, login, senha, email) values (?, 'x', 'x', 'x@x.com')", alunoId);
        jdbc.update("insert into aluno (id, nome, cpf, rg, endereco, curso, saldo_moedas, instituicao_id) " +
                "values (?, 'Aluno', '11122233396', '1', 'Rua', 'Curso', 0, 1)", alunoId);
        LocalDateTime emissao = LocalDateTime.of(2026, 11, 20, 10, 0);
        String[][] cupons = {{"AAAA-AAAA", "true", "false"}, {"BBBB-BBBB", "false", "true"}, {"CCCC-CCCC", "false", "false"}};
        long transacaoId = 9100;
        for (String[] c : cupons) {
            transacaoId++;
            jdbc.update("insert into transacao (id, tipo, data, valor, aluno_id) values (?, 'RESGATE', ?, 10, ?)",
                    transacaoId, Timestamp.valueOf(emissao), alunoId);
            jdbc.update("update transacao set situacao = null where id = ?", transacaoId);
            jdbc.update("insert into cupom (codigo, data_emissao, transacao_id, utilizado, cancelado) values (?, ?, ?, ?, ?)",
                    c[0], Timestamp.valueOf(emissao), transacaoId, Boolean.valueOf(c[1]), Boolean.valueOf(c[2]));
        }

        migracao.run(null);
        migracao.run(null); // idempotente

        List<String> situacoes = jdbc.queryForList("select t.situacao from transacao t join cupom c " +
                "on c.transacao_id = t.id order by c.codigo", String.class);
        assertThat(situacoes).containsExactly("CONFIRMADO", "CANCELADO", "AGUARDANDO_UTILIZACAO");
        assertThat(jdbc.queryForList("select distinct tipo from cupom", String.class)).containsExactly("PRODUTO");
        assertThat(jdbc.queryForList("select data_validade from cupom", Timestamp.class))
                .allMatch(v -> v.toLocalDateTime().equals(emissao.plusDays(30)));
        assertThat(jdbc.queryForObject("select count(*) from information_schema.columns " +
                "where upper(table_name) = 'CUPOM' and upper(column_name) in ('UTILIZADO', 'CANCELADO')", Integer.class))
                .isZero();
    }
}
