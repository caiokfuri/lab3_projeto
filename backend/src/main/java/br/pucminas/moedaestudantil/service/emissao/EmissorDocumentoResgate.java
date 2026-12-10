package br.pucminas.moedaestudantil.service.emissao;

import br.pucminas.moedaestudantil.dao.TransacaoDAO;
import br.pucminas.moedaestudantil.model.CategoriaVantagem;
import br.pucminas.moedaestudantil.model.DocumentoResgate;
import br.pucminas.moedaestudantil.model.TransacaoResgate;
import org.springframework.beans.factory.annotation.Autowired;

import java.security.SecureRandom;
import java.time.LocalDateTime;

/**
 * Padrão Factory Method (funcionalidade 2.4). {@link #emitir} fixa o algoritmo comum de emissão e chama o
 * método-fábrica {@link #criarDocumento}, o único passo que cada categoria implementa.
 */
public abstract class EmissorDocumentoResgate {

    /** Prazo de validade dos documentos. Passará a vir das configurações centralizadas (funcionalidade 2.1). */
    public static final int VALIDADE_DIAS = 30;

    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // sem 0/O e 1/I
    private static final SecureRandom RANDOM = new SecureRandom();

    private TransacaoDAO transacaoDAO;

    @Autowired
    void setTransacaoDAO(TransacaoDAO transacaoDAO) {
        this.transacaoDAO = transacaoDAO;
    }

    /** Categoria de vantagem atendida por este emissor; o {@link CatalogoEmissores} indexa por ela. */
    public abstract CategoriaVantagem categoria();

    /** Método-fábrica: cria o documento concreto com as informações da categoria. */
    protected abstract DocumentoResgate criarDocumento(TransacaoResgate resgate);

    /** Cria o documento, gera um código único (XXXX-XXXX) e define a validade. */
    public final DocumentoResgate emitir(TransacaoResgate resgate, LocalDateTime agora) {
        DocumentoResgate documento = criarDocumento(resgate);
        documento.atribuirCodigo(codigoUnico());
        documento.definirValidade(agora.plusDays(VALIDADE_DIAS));
        return documento;
    }

    private String codigoUnico() {
        String codigo;
        do {
            codigo = novoCodigo();
        } while (transacaoDAO != null && transacaoDAO.existsDocumentoComCodigo(codigo));
        return codigo;
    }

    private static String novoCodigo() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            if (i == 4) sb.append('-');
            sb.append(ALFABETO.charAt(RANDOM.nextInt(ALFABETO.length())));
        }
        return sb.toString();
    }
}
