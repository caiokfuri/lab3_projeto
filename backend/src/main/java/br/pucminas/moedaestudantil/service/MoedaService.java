package br.pucminas.moedaestudantil.service;

import br.pucminas.moedaestudantil.dao.AlunoDAO;
import br.pucminas.moedaestudantil.dao.ProfessorDAO;
import br.pucminas.moedaestudantil.dao.TransacaoDAO;
import br.pucminas.moedaestudantil.dao.VantagemDAO;
import br.pucminas.moedaestudantil.dto.EnvioRequest;
import br.pucminas.moedaestudantil.dto.ExtratoResponse;
import br.pucminas.moedaestudantil.dto.TransacaoResponse;
import br.pucminas.moedaestudantil.dto.UsuarioLogado;
import br.pucminas.moedaestudantil.exception.RecursoNaoEncontradoException;
import br.pucminas.moedaestudantil.exception.RegraNegocioException;
import br.pucminas.moedaestudantil.model.*;
import br.pucminas.moedaestudantil.service.emissao.CatalogoEmissores;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Movimentação de moedas: envio professor → aluno, troca por vantagens, extratos e conferência de cupons.
 * Atua como controlador de caso de uso (GRASP): busca, delega ao modelo (estados do resgate e emissores de
 * documento), persiste e notifica.
 */
@Service
public class MoedaService {

    private static final Logger log = LoggerFactory.getLogger(MoedaService.class);
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ProfessorDAO professorDAO;
    private final AlunoDAO alunoDAO;
    private final VantagemDAO vantagemDAO;
    private final TransacaoDAO transacaoDAO;
    private final EmailService emailService;
    private final CatalogoEmissores catalogoEmissores;

    public MoedaService(ProfessorDAO professorDAO, AlunoDAO alunoDAO, VantagemDAO vantagemDAO,
                        TransacaoDAO transacaoDAO, EmailService emailService, CatalogoEmissores catalogoEmissores) {
        this.professorDAO = professorDAO;
        this.alunoDAO = alunoDAO;
        this.vantagemDAO = vantagemDAO;
        this.transacaoDAO = transacaoDAO;
        this.emailService = emailService;
        this.catalogoEmissores = catalogoEmissores;
    }

    @Transactional
    public TransacaoResponse enviarMoedas(Long professorId, EnvioRequest dados) {
        Professor professor = professorDAO.findById(professorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Professor", professorId));
        Aluno aluno = alunoDAO.findById(dados.alunoId())
                .orElseThrow(() -> new RegraNegocioException(HttpStatus.BAD_REQUEST, "Aluno não encontrado",
                        Map.of("alunoId", "Aluno não encontrado")));

        TransacaoEnvio envio = professor.enviarMoedas(aluno, dados.valor(), dados.motivo());
        transacaoDAO.save(envio);
        emailService.notificarRecebimento(aluno, envio);
        return TransacaoResponse.from(envio);
    }

    /**
     * Solicitado (débito das moedas) → emissão do documento pelo emissor da categoria (Factory Method)
     * → Aguardando utilização (State).
     */
    @Transactional
    public TransacaoResponse resgatarVantagem(Long alunoId, Long vantagemId) {
        Aluno aluno = alunoDAO.findById(alunoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aluno", alunoId));
        Vantagem vantagem = vantagemDAO.findById(vantagemId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Vantagem", vantagemId));

        TransacaoResgate resgate = aluno.resgatarVantagem(vantagem);
        DocumentoResgate documento = catalogoEmissores.emissorPara(vantagem.getCategoria())
                .emitir(resgate, LocalDateTime.now());
        resgate.emitirCupom(documento);
        transacaoDAO.save(resgate);

        emailService.enviarCupomAluno(aluno, documento);
        emailService.enviarConferenciaParceiro(vantagem.getEmpresa(), documento);
        return TransacaoResponse.from(resgate);
    }

    /** Professor: moedas enviadas. Aluno: moedas recebidas e trocas. */
    @Transactional(readOnly = true)
    public ExtratoResponse consultarExtrato(UsuarioLogado usuario) {
        return switch (usuario.perfil()) {
            case ALUNO -> {
                Aluno aluno = alunoDAO.findById(usuario.id())
                        .orElseThrow(() -> new RecursoNaoEncontradoException("Aluno", usuario.id()));
                yield new ExtratoResponse(aluno.getSaldoMoedas(),
                        paraResposta(transacaoDAO.findByAlunoIdOrderByDataDesc(aluno.getId())));
            }
            case PROFESSOR -> {
                Professor professor = professorDAO.findById(usuario.id())
                        .orElseThrow(() -> new RecursoNaoEncontradoException("Professor", usuario.id()));
                yield new ExtratoResponse(professor.getSaldoMoedas(),
                        paraResposta(transacaoDAO.findEnviosDoProfessor(professor.getId())));
            }
            case EMPRESA -> throw RegraNegocioException.acessoNegado();
        };
    }

    @Transactional(readOnly = true)
    public List<TransacaoResponse> listarResgatesDaEmpresa(Long empresaId) {
        return paraResposta(transacaoDAO.findResgatesDaEmpresa(empresaId));
    }

    /**
     * O parceiro confere o código apresentado pelo aluno. O estado do resgate decide: registra o uso, recusa
     * (cancelado, já utilizado...) ou, se o prazo venceu, passa a Expirado. Nesse último caso a transição é
     * gravada mesmo com o erro devolvido à empresa, por isso o rollback não se aplica a regras de negócio.
     */
    @Transactional(noRollbackFor = RegraNegocioException.class)
    public TransacaoResponse confirmarCupom(Long empresaId, String codigo) {
        DocumentoResgate documento = buscarDocumento(codigo)
                .filter(d -> d.getTransacao().getVantagem().getEmpresa().getId().equals(empresaId))
                .orElseThrow(() -> new RegraNegocioException(HttpStatus.NOT_FOUND,
                        "Cupom não encontrado entre os resgates da sua empresa", Map.of("codigo", "Código inválido")));
        TransacaoResgate resgate = documento.getTransacao();

        resgate.confirmarUso(LocalDateTime.now());
        if (resgate.getSituacao() == SituacaoResgate.EXPIRADO) {
            emailService.notificarExpiracaoAluno(documento);
            throw RegraNegocioException.conflito("codigo",
                    "Este cupom expirou em " + DATA.format(documento.getDataValidade()) + " e não pode mais ser utilizado");
        }
        return TransacaoResponse.from(resgate);
    }

    /** O aluno cancela um resgate ainda não utilizado; o estado faz o estorno e a empresa é avisada. */
    @Transactional
    public TransacaoResponse cancelarCupom(Long alunoId, String codigo) {
        Aluno aluno = alunoDAO.findById(alunoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aluno", alunoId));
        DocumentoResgate documento = buscarDocumento(codigo)
                .filter(d -> d.getTransacao().getAluno().getId().equals(alunoId))
                .orElseThrow(() -> new RegraNegocioException(HttpStatus.NOT_FOUND,
                        "Cupom não encontrado entre os seus resgates", Map.of("codigo", "Código inválido")));

        aluno.cancelarResgate(documento.getTransacao());
        emailService.notificarCancelamentoParceiro(documento.getTransacao().getVantagem().getEmpresa(), documento);
        return TransacaoResponse.from(documento.getTransacao());
    }

    /** Rotina diária (00:30): resgates aguardando utilização com o prazo vencido passam a Expirado. */
    @Scheduled(cron = "0 30 0 * * *")
    @Transactional
    public int expirarResgatesVencidos() {
        LocalDateTime agora = LocalDateTime.now();
        List<TransacaoResgate> vencidos =
                transacaoDAO.findResgatesVencidos(SituacaoResgate.AGUARDANDO_UTILIZACAO, agora);
        for (TransacaoResgate resgate : vencidos) {
            resgate.expirar(agora);
            emailService.notificarExpiracaoAluno(resgate.getDocumento());
        }
        if (!vencidos.isEmpty()) {
            log.info("{} resgate(s) expirado(s)", vencidos.size());
        }
        return vencidos.size();
    }

    private java.util.Optional<DocumentoResgate> buscarDocumento(String codigo) {
        String normalizado = codigo == null ? "" : codigo.trim().toUpperCase();
        return transacaoDAO.findDocumentoPorCodigo(normalizado);
    }

    private static List<TransacaoResponse> paraResposta(List<? extends Transacao> transacoes) {
        return transacoes.stream().map(TransacaoResponse::from).toList();
    }
}
