package br.pucminas.moedaestudantil.service;

import br.pucminas.moedaestudantil.model.Aluno;
import br.pucminas.moedaestudantil.model.DocumentoResgate;
import br.pucminas.moedaestudantil.model.EmpresaParceira;
import br.pucminas.moedaestudantil.model.TransacaoEnvio;
import br.pucminas.moedaestudantil.model.Vantagem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClientException;

import java.time.format.DateTimeFormatter;

/**
 * Notificações por e-mail. As mensagens são montadas dentro da transação (com os dados já carregados)
 * e enviadas só depois do commit, para que uma operação desfeita não gere e-mail e uma falha no envio
 * não desfaça a operação.
 * <p>Canal de envio, nesta ordem: API HTTP da Brevo (nuvem), SMTP ({@code spring.mail.host}) ou,
 * sem nenhum configurado, simulação no log.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final BrevoEmailClient brevo;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final String remetente;

    public EmailService(BrevoEmailClient brevo, ObjectProvider<JavaMailSender> mailSender,
                        @Value("${app.email.remetente}") String remetente) {
        this.brevo = brevo;
        this.mailSender = mailSender;
        this.remetente = remetente;
    }

    public void notificarRecebimento(Aluno aluno, TransacaoEnvio transacao) {
        enviar(aluno.getEmail(), "Você recebeu " + transacao.getValor() + " moedas!",
                """
                Olá, %s!

                O(A) professor(a) %s enviou %d moedas para você em %s.

                Motivo: %s

                Seu saldo atual é de %d moedas. Acesse o sistema para trocá-las por vantagens.

                Sistema de Moeda Estudantil
                """.formatted(aluno.getNome(), transacao.getProfessor().getNome(), transacao.getValor(),
                        DATA.format(transacao.getData()), transacao.getMotivo(), aluno.getSaldoMoedas()));
    }

    /** O corpo do documento vem do próprio documento (polimorfismo): cada categoria monta seus detalhes. */
    public void enviarCupomAluno(Aluno aluno, DocumentoResgate documento) {
        Vantagem vantagem = documento.getTransacao().getVantagem();
        enviar(aluno.getEmail(), documento.tipoDocumento() + ": " + vantagem.getNome() + " (" + documento.getCodigo() + ")",
                """
                Olá, %s!

                Você trocou %d moedas pela vantagem "%s", oferecida por %s.

                %s
                Apresente este código ao parceiro. Emitido em %s. Seu saldo atual é de %d moedas.

                Sistema de Moeda Estudantil
                """.formatted(aluno.getNome(), vantagem.getCustoMoedas(), vantagem.getNome(),
                        vantagem.getEmpresa().getNome(), documento.conteudoParaEnvio(),
                        DATA.format(documento.getDataEmissao()), aluno.getSaldoMoedas()));
    }

    public void enviarConferenciaParceiro(EmpresaParceira empresa, DocumentoResgate documento) {
        Vantagem vantagem = documento.getTransacao().getVantagem();
        Aluno aluno = documento.getTransacao().getAluno();
        enviar(empresa.getEmail(), "Novo resgate: " + vantagem.getNome() + " (" + documento.getCodigo() + ")",
                """
                Olá, %s!

                O(A) aluno(a) %s resgatou a vantagem "%s" em %s.

                %s
                Quando o aluno apresentar o documento, confira se o código é o mesmo e registre a utilização
                na tela "Resgates" do sistema.

                Sistema de Moeda Estudantil
                """.formatted(empresa.getNome(), aluno.getNome(), vantagem.getNome(),
                        DATA.format(documento.getDataEmissao()), documento.conteudoParaEnvio()));
    }

    public void notificarCancelamentoParceiro(EmpresaParceira empresa, DocumentoResgate documento) {
        Vantagem vantagem = documento.getTransacao().getVantagem();
        Aluno aluno = documento.getTransacao().getAluno();
        enviar(empresa.getEmail(), "Resgate cancelado: " + vantagem.getNome() + " (" + documento.getCodigo() + ")",
                """
                Olá, %s!

                O(A) aluno(a) %s cancelou o resgate da vantagem "%s".

                CÓDIGO CANCELADO: %s

                Este documento não é mais válido para troca presencial.

                Sistema de Moeda Estudantil
                """.formatted(empresa.getNome(), aluno.getNome(), vantagem.getNome(), documento.getCodigo()));
    }

    public void notificarExpiracaoAluno(DocumentoResgate documento) {
        Vantagem vantagem = documento.getTransacao().getVantagem();
        Aluno aluno = documento.getTransacao().getAluno();
        enviar(aluno.getEmail(), "Seu resgate expirou: " + vantagem.getNome() + " (" + documento.getCodigo() + ")",
                """
                Olá, %s!

                O prazo para usar o documento %s da vantagem "%s" terminou sem que ele fosse utilizado.

                As moedas de resgates expirados não são devolvidas.

                Sistema de Moeda Estudantil
                """.formatted(aluno.getNome(), documento.getCodigo(), vantagem.getNome()));
    }

    private void enviar(String para, String assunto, String corpo) {
        SimpleMailMessage mensagem = new SimpleMailMessage();
        mensagem.setFrom(remetente);
        mensagem.setTo(para);
        mensagem.setSubject(assunto);
        mensagem.setText(corpo);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    despachar(mensagem);
                }
            });
        } else {
            despachar(mensagem);
        }
    }

    private void despachar(SimpleMailMessage mensagem) {
        if (brevo.configurado()) {
            try {
                brevo.enviar(remetente, mensagem.getTo()[0], mensagem.getSubject(), mensagem.getText());
                log.info("E-mail enviado (Brevo) para {}: {}", mensagem.getTo()[0], mensagem.getSubject());
            } catch (RestClientException e) {
                log.warn("Falha ao enviar e-mail (Brevo) para {}: {}", mensagem.getTo()[0], e.getMessage());
            }
            return;
        }

        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.info("[e-mail simulado] Para: {} | Assunto: {}\n{}",
                    String.join(", ", mensagem.getTo()), mensagem.getSubject(), mensagem.getText());
            return;
        }
        try {
            sender.send(mensagem);
            log.info("E-mail enviado para {}: {}", String.join(", ", mensagem.getTo()), mensagem.getSubject());
        } catch (MailException e) {
            log.warn("Falha ao enviar e-mail para {}: {}", String.join(", ", mensagem.getTo()), e.getMessage());
        }
    }
}
