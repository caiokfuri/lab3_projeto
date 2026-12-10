package br.pucminas.moedaestudantil.config;

import br.pucminas.moedaestudantil.service.emissao.EmissorDocumentoResgate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * Converte dados anteriores à Release 3 (bancos que já existiam, como o PostgreSQL da Render).
 * O {@code ddl-auto=update} cria as colunas novas, mas não migra dados nem remove colunas:
 * <ul>
 *   <li>{@code cupom.utilizado}/{@code cupom.cancelado} viram {@code transacao.situacao} (padrão State) e são
 *       removidas — {@code utilizado} é NOT NULL sem default e impediria gravar novos documentos;</li>
 *   <li>resgates sem situação ficam Aguardando utilização;</li>
 *   <li>documentos sem validade recebem emissão + {@value EmissorDocumentoResgate#VALIDADE_DIAS} dias.</li>
 * </ul>
 * Idempotente: em banco novo ou já migrado, não altera nada.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MigracaoLab05 implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MigracaoLab05.class);

    private final JdbcTemplate jdbc;
    private final DataSource dataSource;

    public MigracaoLab05(JdbcTemplate jdbc, DataSource dataSource) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws SQLException {
        int alterados = 0;
        if (colunaExiste("cupom", "utilizado")) {
            alterados += jdbc.update("update transacao set situacao = 'CONFIRMADO' where situacao is null "
                    + "and id in (select transacao_id from cupom where utilizado = true)");
            if (colunaExiste("cupom", "cancelado")) {
                alterados += jdbc.update("update transacao set situacao = 'CANCELADO' where situacao is null "
                        + "and id in (select transacao_id from cupom where cancelado = true)");
                jdbc.execute("alter table cupom drop column cancelado");
            }
            jdbc.execute("alter table cupom drop column utilizado");
            log.info("Migração Lab05: colunas cupom.utilizado/cancelado convertidas em transacao.situacao");
        }
        alterados += jdbc.update("update transacao set situacao = 'AGUARDANDO_UTILIZACAO' "
                + "where tipo = 'RESGATE' and situacao is null");

        var semValidade = jdbc.queryForList("select id, data_emissao from cupom where data_validade is null");
        for (var linha : semValidade) {
            Timestamp emissao = (Timestamp) linha.get("data_emissao");
            jdbc.update("update cupom set data_validade = ? where id = ?",
                    Timestamp.valueOf(emissao.toLocalDateTime().plusDays(EmissorDocumentoResgate.VALIDADE_DIAS)),
                    linha.get("id"));
            alterados++;
        }
        if (alterados > 0) {
            log.info("Migração Lab05: {} registro(s) atualizado(s)", alterados);
        }
    }

    /** Consulta o catálogo do banco; H2 guarda os nomes em maiúsculas e o PostgreSQL em minúsculas. */
    private boolean colunaExiste(String tabela, String coluna) throws SQLException {
        try (Connection conexao = dataSource.getConnection()) {
            DatabaseMetaData meta = conexao.getMetaData();
            for (String[] nomes : new String[][]{{tabela, coluna}, {tabela.toUpperCase(), coluna.toUpperCase()}}) {
                try (ResultSet rs = meta.getColumns(null, null, nomes[0], nomes[1])) {
                    if (rs.next()) return true;
                }
            }
            return false;
        }
    }
}
