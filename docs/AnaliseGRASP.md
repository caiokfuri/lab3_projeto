# Análise de Problemas com Padrões GRASP — Sistema de Moeda Estudantil

Este documento apresenta os problemas identificados no código-fonte da branch `release_02` sob a perspectiva dos **padrões GRASP** (*General Responsibility Assignment Software Patterns*), indicando os pontos afetados e as melhorias recomendadas.

---

## 1. Polymorphism (Polimorfismo) e Low Coupling (Baixo Acoplamento)

### Problema 1.1 — Uso de `instanceof` e cast explícito no DTO de transação
- **Onde:** `backend/src/main/java/br/pucminas/moedaestudantil/dto/TransacaoResponse.java` (método `from(Transacao t)`, linhas 28–39).
- **Descrição:** O método verifica o tipo concreto com `if (t instanceof TransacaoEnvio e)` e assume no `else` que qualquer outra subclasse é `TransacaoResgate` com um cast direto `(TransacaoResgate) t`.
- **Impacto:** Viola **Polymorphism** e **Open/Closed**. A criação de qualquer nova subclasse de `Transacao` (como estorno, bônus ou ajuste) quebrará o código em tempo de execução com `ClassCastException`.
- **Recomendação:** Delegar a conversão ou o resumo da transação para métodos polimórficos na própria hierarquia `Transacao` (ou usar `sealed class` + pattern matching exaustivo).

### Problema 1.2 — `switch` por perfil de usuário no serviço de moedas
- **Onde:** `backend/src/main/java/br/pucminas/moedaestudantil/service/MoedaService.java` (método `consultarExtrato(UsuarioLogado usuario)`, linhas 70–86).
- **Descrição:** O serviço faz `switch (usuario.perfil())` (`ALUNO`, `PROFESSOR`, `EMPRESA`) para buscar entidades em DAOs distintos e montar o `ExtratoResponse`.
- **Impacto:** Aumenta o acoplamento de `MoedaService` com todos os perfis e obriga alterar o serviço sempre que um novo perfil ou regra de extrato surgir.
- **Recomendação:** Aplicar **Polymorphism** (estratégias de extrato por perfil ou método na hierarquia/serviço especializado).

---

## 2. Information Expert (Especialista na Informação) e Low Coupling (Lei de Demeter)

### Problema 2.1 — Regra de confirmação de cupom fora da classe `Cupom`
- **Onde:** `backend/src/main/java/br/pucminas/moedaestudantil/service/MoedaService.java` (método `confirmarCupom`, linhas 95–106).
- **Descrição:** `MoedaService` verifica `cupom.isUtilizado()`, altera `cupom.setUtilizado(true)` diretamente e navega por quatro objetos encadeados (`c.getTransacao().getVantagem().getEmpresa().getId()`).
- **Impacto:** Viola **Information Expert** e a **Lei de Demeter** (acoplamento estrutural profundo). `Cupom` já possui os dados necessários para validar e alterar seu próprio estado.
- **Recomendação:** Mover a lógica de validação de posse e transição de estado para métodos de domínio em `Cupom` (ex.: `cupom.pertenceAEmpresa(empresaId)` e `cupom.confirmarUso()`).

### Problema 2.2 — Montagem de e-mails acoplada ao grafo completo do domínio
- **Onde:** `backend/src/main/java/br/pucminas/moedaestudantil/service/EmailService.java` (métodos `enviarCupomAluno` e `enviarConferenciaParceiro`, linhas 56–92).
- **Descrição:** `EmailService` acessa `cupom.getTransacao().getVantagem().getEmpresa().getNome()` e atributos internos de `Aluno` e `TransacaoEnvio` para formatar os textos.
- **Impacto:** Viola **Low Coupling** — qualquer mudança na estrutura de navegação entre `Cupom`, `TransacaoResgate`, `Vantagem` e `EmpresaParceira` impacta o serviço de e-mail.
- **Recomendação:** Passar um objeto de dados/DTO específico para notificação ou expor métodos auxiliares no domínio para reduzir a navegação em cadeia.

---

## 3. High Cohesion (Alta Coesão) e Low Coupling (Baixo Acoplamento)

### Problema 3.1 — Serviço `MoedaService` sobrecarregado
- **Onde:** `backend/src/main/java/br/pucminas/moedaestudantil/service/MoedaService.java` (linhas 23–111).
- **Descrição:** Uma única classe concentra cinco responsabilidades distintas: (1) envio de moedas por professores, (2) resgate de vantagens por alunos, (3) consulta de extrato de alunos e professores, (4) listagem de resgates da empresa e (5) confirmação de cupons. Para isso, injeta 5 dependências (`ProfessorDAO`, `AlunoDAO`, `VantagemDAO`, `TransacaoDAO`, `EmailService`).
- **Impacto:** Reduz a **Coesão** e aumenta o **Acoplamento** da camada de serviço.
- **Recomendação:** Separar em serviços menores e mais coesos (por exemplo, `ExtratoService` e `CupomService`).

### Problema 3.2 — Entidades de domínio acopladas à camada HTTP (`HttpStatus`)
- **Onde:**
  - `backend/src/main/java/br/pucminas/moedaestudantil/model/Professor.java` (linhas 5, 63–65 e 79–81)
  - `backend/src/main/java/br/pucminas/moedaestudantil/model/Aluno.java` (linhas 5 e 42–43)
- **Descrição:** As entidades de domínio importam `org.springframework.http.HttpStatus` e lançam `RegraNegocioException(HttpStatus.UNPROCESSABLE_ENTITY, ...)` com mapas de campos HTTP.
- **Impacto:** Viola **Low Coupling** e **Protected Variations** ao misturar regras de negócio puras com detalhes de transporte REST/HTTP.
- **Recomendação:** Lançar exceções de domínio puras (sem `HttpStatus`) nas entidades e mapear o código HTTP adequado no `GlobalExceptionHandler` ou na camada de controller/service.

---

## 4. Creator (Criador)

### Problema 4.1 — Instanciação e preenchimento externo de `Vantagem`
- **Onde:** `backend/src/main/java/br/pucminas/moedaestudantil/service/VantagemService.java` (método `cadastrar`, linhas 58–62).
- **Descrição:** `VantagemService` cria `new Vantagem()` vazio, preenche seus campos por setters e só depois associa à `EmpresaParceira` via `empresa.cadastrarVantagem(vantagem)`.
- **Impacto:** Como `EmpresaParceira` agrega `Vantagem` (`@OneToMany(cascade = CascadeType.ALL)`), ela (ou um método fábrica em `Vantagem`) deveria ser a responsável por criar e garantir as invariantes iniciais da entidade.
- **Observação positiva:** Nos fluxos de `Professor.enviarMoedas(...)` e `Aluno.resgatarVantagem(...)`, o padrão **Creator** já é aplicado corretamente no domínio.

---

## 5. Protected Variations (Variações Protegidas)

### Problema 5.1 — Armazenamento de sessões acoplado a `ConcurrentHashMap` em memória
- **Onde:** `backend/src/main/java/br/pucminas/moedaestudantil/service/AuthService.java` (linha 37).
- **Descrição:** `AuthService` mantém as sessões diretamente em um `ConcurrentHashMap<String, Sessao>`, sem uma interface de abstração (ex.: `SessaoRepository` ou `TokenStore`).
- **Impacto:** Dificulta evoluir a autenticação para banco de dados, Redis ou JWT sem alterar a lógica principal de `AuthService`.
- **Recomendação:** Introduzir uma interface de repositório/armazenamento de sessões (**Indirection** + **Protected Variations**).
