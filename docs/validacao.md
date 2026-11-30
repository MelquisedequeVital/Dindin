# Validação dos formulários do dindin (RNF 04)

> **RNF 04:** Utilizar validação e campos de mensagens para mostrar erros em todos os formulários.

Este documento explica **cada mudança** feita para atender o RNF 04, com base no material **08 - Spring MVC - Validação** e na prática **BitBank.08 (Spring Validation)**. Para cada mudança, ele diz **o que mudou**, **onde** e **por quê**.

---

## Sumário

- [Parte 0 — Como a validação funciona](#parte-0--como-a-validação-funciona)
- [Parte 1 — Dependência](#parte-1--dependência)
- [Parte 2 — Onde ficam as regras (DTOs e entidades)](#parte-2--onde-ficam-as-regras-dtos-e-entidades)
- [Parte 3 — Validações avançadas (grupos e validador customizado)](#parte-3--validações-avançadas-grupos-e-validador-customizado)
- [Parte 4 — Controllers](#parte-4--controllers)
- [Parte 5 — Templates](#parte-5--templates)
- [Parte 6 — Erros de conversão (`messages.properties`)](#parte-6--erros-de-conversão-messagesproperties)
- [Parte 7 — Correções feitas no caminho](#parte-7--correções-feitas-no-caminho)
- [Mapa: formulário → regras](#mapa-formulário--regras)
- [Como testar](#como-testar)
- [O que ficou de fora](#o-que-ficou-de-fora)

---

# Parte 0 — Como a validação funciona

O fluxo de um POST validado tem 4 etapas:

```
 navegador                     Spring MVC                               controller
 ─────────   POST /contas    ──────────────────────────────────────    ──────────────────────────
 numero=12a  ───────────────▶ 1. BINDING: cria o ContaForm e copia      3. if (result.hasErrors())
 descricao=                     os campos do form para ele                   return "contas/form";
                                (texto "abc" num BigDecimal = erro        (devolve o MESMO form)
                                 de conversão, "typeMismatch")
                              2. VALIDAÇÃO (@Valid): roda as anotações
                                 @NotBlank, @Pattern... e guarda cada
                                 falha no BindingResult
                                                                          4. Thymeleaf: th:errors
                                                                             mostra cada mensagem
                                                                             embaixo do campo
```

Peças envolvidas:

| Peça | Papel |
|---|---|
| **Bean Validation (Jakarta Validation)** | Padrão Java de validação. As regras viram **anotações** nos campos: `@NotBlank`, `@Size`, `@Email`... |
| **Hibernate Validator** | A implementação desse padrão que o Spring usa (vem com o starter). |
| **`@Valid`** | No parâmetro do controller: "valide este objeto depois de preencher". |
| **`BindingResult`** | Guarda os erros de conversão e de validação. **Precisa vir logo depois** do objeto validado na lista de parâmetros. Sem ele, o Spring lança exceção (erro 400) em vez de deixar você tratar. |
| **`th:errors` / `#fields.hasErrors`** | No Thymeleaf: lê os erros do `BindingResult` e mostra na tela. |

**Por que não redirecionar quando há erro?** Como o roteiro do professor explica, o POST com erro **não mudou nada** no sistema. Por isso o controller devolve o template direto (forward), sem `redirect:`. Isso mantém no model o objeto com o que o usuário digitou e o `BindingResult` com os erros. Um redirect perderia os dois.

---

# Parte 1 — Dependência

**Arquivo:** `pom.xml`

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

**Por quê:** sem esse starter, as anotações `jakarta.validation.*` nem existem no classpath, e o `@Valid` não faz nada. Ele traz a API (Jakarta Validation) e a implementação (Hibernate Validator).

> Depois de mudar o `pom.xml`, faça **Reload Project** no Maven da IDE.

---

# Parte 2 — Onde ficam as regras (DTOs e entidades)

As anotações ficam na classe que **recebe os dados do formulário**. No dindin, alguns formulários usam um DTO (classe feita só para o form) e outros usam a própria entidade.

## 2.1 `CorrentistaForm` (DTO novo)

**Arquivo:** `model/dtos/CorrentistaForm.java` (novo)
**Usado em:** cadastro público (`/cadastro`) e cadastro pelo admin (`/admin/correntistas/novo`)

```java
@NotBlank(message = "Campo obrigatório!")
@Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
private String nome;

@NotBlank(message = "Campo obrigatório!")
@Email(message = "Informe um email válido!")
@Size(max = 100, message = "O email deve ter no máximo 100 caracteres")
private String username;

@NotBlank(message = "Campo obrigatório!")
@Size(min = 5, max = 70, message = "Senha deve ter entre 5 a 70 caracteres")
private String password;

@NotNull(message = "Selecione a permissão", groups = CadastroPeloAdmin.class)
private Role role;
```

**Por que um DTO, e não anotar `Correntista`?**

1. **O formulário tem campos que `Correntista` não tem.** `username` e `password` ficam na tabela `users` (Spring Security), e `role` fica em `authorities`. Antes, eles chegavam como parâmetros soltos (`String username, String password`), e parâmetro solto não tem onde pendurar anotação nem como aparecer no `th:errors`.
2. **Mass assignment.** Ligar o form direto na entidade deixa o usuário mandar no POST campos que não estão no form, como `id`, `user.username` ou `contas`. Com o DTO, só os 4 campos acima podem ser preenchidos.

As mensagens são as que o roteiro BitBank.08 pede para o correntista: "Campo obrigatório!", "Informe um email válido!" e "Senha deve ter entre 5 a 70 caracteres".

> **Detalhe sobre `@Email`:** ele considera `null` e `""` válidos, porque essa checagem é papel do `@NotBlank`. Por isso os dois aparecem juntos. O mesmo vale para quase todas as anotações: só `@NotNull`, `@NotEmpty` e `@NotBlank` reclamam de valor vazio.

## 2.2 `ContaForm` (DTO que já existia)

**Arquivo:** `model/dtos/ContaForm.java`
**Usado em:** nova conta (`/contas/nova`)

```java
@NotBlank(message = "Campo obrigatório!")
@Pattern(regexp = "\\d{0,6}", message = "Informe um número de até 6 dígitos")
private String numero;

@NotBlank(message = "Campo obrigatório!")
@Size(max = 100, message = "A descrição deve ter no máximo 100 caracteres")
private String descricao;

@NotNull(message = "Selecione o tipo da conta")
private TipoConta tipoConta;

@DecimalMin(value = "0.01", message = "O limite deve ser maior que zero")
@Digits(integer = 10, fraction = 2, message = "Informe um valor com até 2 casas decimais")
private BigDecimal limiteCredito;

@Min(value = 1, message = "O dia de fechamento deve estar entre 1 e 31")
@Max(value = 31, message = "O dia de fechamento deve estar entre 1 e 31")
private Integer diaFechamento;
```

E na classe toda: `@CamposCartaoCredito` (explicado na [Parte 3](#32-validador-customizado-camposcartaocredito)).

**Por quê:**

- **`numero`:** "obrigatório e formado apenas por até 6 dígitos" é exatamente a regra que o roteiro pede para a conta do BitBank. A expressão regular é `\d{0,6}`, e não `\d{1,6}`, de propósito: com `{1,6}`, um número vazio falhava no `@NotBlank` **e** no `@Pattern`, e a tela mostrava duas mensagens para o mesmo erro. Com `{0,6}`, o vazio passa no `@Pattern` e só o `@NotBlank` reclama.
- **`limiteCredito` e `diaFechamento`** não têm `@NotNull`, porque só são obrigatórios para **cartão**. Uma conta corrente deixa os dois em branco. `@DecimalMin`, `@Digits`, `@Min` e `@Max` ignoram `null`, então só checam a faixa quando o valor foi digitado. A obrigatoriedade fica com o validador customizado.

## 2.3 `Transacao` (entidade)

**Arquivo:** `model/Transacao.java`
**Usado em:** nova e editar transação (`/transacoes/nova/{contaId}` e `/transacoes/editar/{id}`)

```java
@NotNull(message = "Campo obrigatório!")
private LocalDate data;

@NotBlank(message = "Campo obrigatório!")
@Size(max = 100, message = "A descrição deve ter no máximo 100 caracteres")
private String descricao;

@NotNull(message = "Campo obrigatório!")
@DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
@Digits(integer = 10, fraction = 2, message = "Informe um valor com até 2 casas decimais")
private BigDecimal valor;

@Valid
private List<Comentario> comentarios;
```

**Por quê:**

- **`valor` maior que zero:** quem decide se a transação é entrada ou saída é a **natureza da categoria** (`Natureza.aplicarImpactoFinanceiro`). O valor digitado é sempre positivo, e um valor negativo inverteria o sinal duas vezes.
- **`@Valid` na lista de comentários:** é a **validação em cadeia** dos slides ("Grafos de objetos"). Sem ele, o validador olharia só os campos da `Transacao` e ignoraria o `@Size` de cada `Comentario`.
- **A categoria não tem anotação.** A explicação está na [Parte 4.4](#44-transacaocontroller).

> **Anotar a entidade também protege o banco.** Com o Hibernate Validator no classpath, o Hibernate roda as mesmas anotações antes de cada `INSERT`/`UPDATE`. Se algum código salvar uma `Transacao` inválida sem passar pelo controller, o erro aparece antes de chegar ao PostgreSQL.

## 2.4 `Comentario` (entidade)

**Arquivo:** `model/Comentario.java`

```java
// Sem @NotBlank: no form de transação, apagar o texto é o jeito de remover o comentário.
@Size(max = 255, message = "O comentário deve ter no máximo 255 caracteres")
private String texto;
```

**Por quê:** a coluna `texto` é `varchar(255)`. Antes, um texto maior passava pelo controller e estourava erro do PostgreSQL ("value too long"), resultando numa página de erro 500. **Não** coloquei `@NotBlank`, porque o formulário de transação usa o texto vazio para remover o comentário ("Dica: apague o texto de um comentário para removê-lo ao salvar"), e um `@NotBlank` quebraria esse fluxo.

## 2.5 `Categoria` (entidade)

**Arquivo:** `model/Categoria.java`
**Usado em:** nova e editar categoria (`/admin/categorias/nova` e `/admin/categorias/{id}/editar`)

```java
@NotBlank(message = "Campo obrigatório!")
@Size(max = 50, message = "O nome deve ter no máximo 50 caracteres")
private String nome;

@NotNull(message = "Selecione a natureza")
private Natureza natureza;

@Min(value = 1, message = "A ordem deve ser maior ou igual a 1")
private Integer ordem;
```

**Por quê:** substitui o `if` manual que existia no `salvarCategoria`:

```java
// ANTES: uma mensagem só, genérica, no topo da página
if (categoria.getNome() == null || categoria.getNome().isBlank() || categoria.getNatureza() == null) {
    model.addAttribute("mensagemErro", "Informe o nome e a natureza da categoria.");
```

Agora cada campo tem a sua mensagem, embaixo dele, e a regra fica declarada na própria classe.

---

# Parte 3 — Validações avançadas (grupos e validador customizado)

## 3.1 Grupo de validação: `CadastroPeloAdmin`

**Arquivos:** `validation/CadastroPeloAdmin.java` (novo), `CorrentistaForm`, `AdminController`

O mesmo `CorrentistaForm` serve para dois formulários com uma diferença:

| | Cadastro público | Cadastro pelo admin |
|---|---|---|
| Tem o campo `role`? | não | sim (select "Permissão") |
| `role` obrigatório? | não | **sim** |

Se o `@NotNull` da `role` fosse sempre validado, o cadastro público nunca passaria, porque esse form não manda `role`. A solução é o **agrupamento de validadores** dos slides:

```java
// 1. Um grupo é só uma interface vazia, usada como "etiqueta"
public interface CadastroPeloAdmin { }

// 2. A anotação diz a qual grupo pertence
@NotNull(message = "Selecione a permissão", groups = CadastroPeloAdmin.class)
private Role role;

// 3. O controller do admin pede os dois grupos
@Validated({ Default.class, CadastroPeloAdmin.class }) CorrentistaForm form
```

- Anotações **sem** `groups` pertencem ao grupo `Default`.
- O `@Valid` (Jakarta) só valida o grupo `Default`, então o cadastro público ignora a `role`.
- Para escolher grupos, é preciso o `@Validated` (do Spring). O admin pede `Default` (nome, email e senha) **e** `CadastroPeloAdmin` (role).

> **Segurança:** o cadastro público **ignora** a `role` mesmo que alguém a envie no POST (por exemplo, editando o HTML no navegador). O `AuthController` sempre chama `usuarioService.cadastrar(form, Role.ROLE_CORRENTISTA)`. Isso foi testado: um POST com `role=ROLE_ADMINISTRADOR` em `/cadastro` gravou o usuário como `ROLE_CORRENTISTA`.

## 3.2 Validador customizado: `@CamposCartaoCredito`

**Arquivos:** `validation/CamposCartaoCredito.java` e `validation/CamposCartaoCreditoValidator.java` (novos)

**Regra:** *se* o tipo da conta for `CREDITO`, *então* limite e dia de fechamento são obrigatórios.

Nenhuma anotação pronta expressa um "se... então" entre campos. É a **validação com mais de uma propriedade** dos slides, que segue os passos de um validador customizado.

**Passo 1, a anotação.** Ela vai na **classe** (`ElementType.TYPE`), porque precisa enxergar vários campos:

```java
@Constraint(validatedBy = CamposCartaoCreditoValidator.class) // quem executa a regra
@Target(ElementType.TYPE)                                     // vai na classe
@Retention(RetentionPolicy.RUNTIME)                           // precisa existir em tempo de execução
public @interface CamposCartaoCredito {
    String message() default "Campo obrigatório para cartão de crédito!";
    Class<?>[] groups() default {};                    // obrigatório pela especificação
    Class<? extends Payload>[] payload() default {};   // obrigatório pela especificação
}
```

**Passo 2, o validador.** Ele implementa `ConstraintValidator<Anotação, TipoValidado>`:

```java
public boolean isValid(ContaForm form, ConstraintValidatorContext context) {
    if (form == null || form.getTipoConta() != TipoConta.CREDITO) {
        return true; // conta corrente: nada a exigir
    }
    boolean valido = true;
    context.disableDefaultConstraintViolation();

    if (form.getLimiteCredito() == null) {
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
               .addPropertyNode("limiteCredito")   // "pendura" o erro no campo
               .addConstraintViolation();
        valido = false;
    }
    // ... o mesmo para diaFechamento
    return valido;
}
```

**Passo 3, o uso:** `@CamposCartaoCredito` em cima de `public class ContaForm`.

**O truque do `addPropertyNode`:** o erro de uma validação de **classe** é, por padrão, um erro **global**, sem campo. Ele só apareceria com `#fields.hasGlobalErrors()`, no topo do form. O `disableDefaultConstraintViolation()` desliga esse erro global, e o `addPropertyNode("limiteCredito")` cria um erro **preso ao campo**. Assim o `th:errors="*{limiteCredito}"` mostra a mensagem embaixo do input certo, igual a qualquer outra validação.

---

# Parte 4 — Controllers

O padrão aplicado em todos os POSTs de formulário:

```java
@PostMapping
public String salvar(@Valid @ModelAttribute("nomeNoTemplate") Form form,
                     BindingResult result,          // 1. LOGO depois do objeto validado
                     Model model, RedirectAttributes attr) {

    // 2. regras que dependem do banco viram erro de campo
    if (!result.hasFieldErrors("campo") && jaExisteNoBanco(form.getCampo())) {
        result.rejectValue("campo", "codigo.do.erro", "Mensagem para o usuário");
    }

    // 3. com erro: devolve o MESMO template (sem redirect)
    if (result.hasErrors()) {
        model.addAttribute(...);   // listas que o form precisa (selects)
        return "pasta/form";
    }

    // 4. sem erro: salva e aí sim redireciona (padrão Post/Redirect/Get)
    service.salvar(...);
    attr.addFlashAttribute("mensagemSucesso", "...");
    return "redirect:/lista";
}
```

Três detalhes desse padrão:

- **`@ModelAttribute("nome")`:** é o nome com que o objeto vai para o template (`th:object="${nome}"`). Sem ele, o Spring usa o nome da classe com a primeira letra minúscula (`ContaForm` vira `contaForm`). Deixei explícito para ficar claro qual `th:object` corresponde a qual parâmetro.
- **`result.rejectValue(...)`:** regras como "email já cadastrado" precisam consultar o banco, então não dá para fazê-las com uma anotação simples. O `rejectValue` coloca o erro no mesmo `BindingResult` das anotações, e na tela ele aparece igual a qualquer outro.
- **`!result.hasFieldErrors("campo") &&`:** só consulta o banco se o campo já passou nas anotações. Não faz sentido procurar no banco um email vazio ou mal formatado.

## 4.1 `AuthController` (cadastro público)

| Antes | Depois |
|---|---|
| `cadastrar(Correntista usuario, String username, String password, ...)` | `cadastrar(@Valid @ModelAttribute("correntistaForm") CorrentistaForm form, BindingResult result, ...)` |
| Email repetido: flash `mensagemErro` + `redirect:/cadastro` (o que foi digitado se perdia) | `result.rejectValue("username", ...)` + `return "auth/cadastro"` (o form volta preenchido) |
| GET adicionava `usuario` (um `Correntista`) no model | GET adiciona `correntistaForm` (um `CorrentistaForm`) |

## 4.2 `AdminController`

**Novo correntista:**

| Antes | Depois |
|---|---|
| `adicionarCorrentista(Correntista usuario, String username, String password, Role role, ...)` | `adicionarCorrentista(@Validated({Default.class, CadastroPeloAdmin.class}) @ModelAttribute("correntistaForm") CorrentistaForm form, BindingResult result, ...)` |
| Username repetido: flash `mensagemUsernameInvalido` + redirect | `result.rejectValue("username", ...)` + volta ao form |
| Nenhuma mensagem de sucesso | Flash `"Correntista cadastrado com sucesso."` |

Com erro, o controller adiciona `roles` de novo no model, porque o `<select>` de permissão precisa das opções para ser desenhado.

**Salvar categoria:** recebe `@Valid @ModelAttribute("categoria") Categoria categoria, BindingResult result`. O `if` manual de nome e natureza foi substituído pelo `result.hasErrors()`. A checagem de "categoria não encontrada" na edição continuou, porque é uma regra de existência, não de formato.

## 4.3 `ContaController`

| Antes | Depois |
|---|---|
| `if (numero vazio)` + flash `mensagemContaInvalida` + redirect | `@NotBlank` + `@Pattern` no `ContaForm` |
| `contaService.contaJaExiste(numero, correntistaId)` | `contaService.numeroJaExiste(numero)` + `result.rejectValue("numero", ...)` |
| Sem mensagem de sucesso | Flash `"Conta cadastrada com sucesso!"` |

A troca da checagem de número repetido foi uma correção de bug, explicada na [Parte 7](#71-número-de-conta-repetido-entre-correntistas).

## 4.4 `TransacaoController`

```java
public String salvarTransacao(@Valid @ModelAttribute("transacao") Transacao transacao, BindingResult result,
                              @RequestParam(...) String novoComentario, Model model, ...) {

    if (transacao.getCategoria() == null || transacao.getCategoria().getId() == null) {
        result.rejectValue("categoria.id", "categoria.obrigatoria", "Selecione uma categoria");
    } else if (categoriaService.findById(transacao.getCategoria().getId()).isEmpty()) {
        result.rejectValue("categoria.id", "categoria.invalida", "Categoria inválida");
    }

    if (novoComentario != null && novoComentario.trim().length() > 255) {
        model.addAttribute("erroNovoComentario", "O comentário deve ter no máximo 255 caracteres");
    }

    if (result.hasErrors() || model.containsAttribute("erroNovoComentario")) {
        model.addAttribute("categorias", categoriaService.findAllAtivas());
        return "transacoes/form";
    }
    ...
```

**Por que a categoria é checada no controller, e não com `@NotNull`?** O `<select>` envia o campo `categoria.id`. Quando o usuário deixa "-- Selecione --", chega `categoria.id=""`, e o Spring, para conseguir chamar `setId(null)`, **cria** um objeto `Categoria` vazio. Resultado: `transacao.getCategoria()` **não é null**, e um `@NotNull` não pegaria. A checagem no controller olha o `id` e aproveita para conferir se a categoria existe, porque alguém poderia mandar `categoria.id=999` editando o HTML.

**Por que `novoComentario` tem um tratamento separado?** Ele não é campo de `Transacao`: é um `@RequestParam` solto. Por isso o erro não pode ir para o `BindingResult` com `rejectValue` (não existe a propriedade `novoComentario`). Ele vai para o model como `erroNovoComentario`, e o template o mostra do mesmo jeito.

## 4.5 `ComentarioController`

O formulário de comentário fica dentro do extrato (uma linha por transação), e o fluxo dele já era **redirect com mensagem flash**. Mantive esse fluxo, porque reexibir o extrato inteiro só para um erro de comentário seria complicado, e só acrescentei a regra de tamanho:

```java
if (texto.trim().length() > 255) {
    redirectAttributes.addFlashAttribute("mensagemErro", "O comentário deve ter no máximo 255 caracteres.");
    return "redirect:/contas/" + contaId;
}
```

O extrato já mostrava `mensagemErro` no topo. O input também ganhou `maxlength="255"`, que impede de digitar além do limite no navegador. O servidor continua checando, porque o `maxlength` pode ser removido editando o HTML.

## 4.6 `UsuarioService`

Ganhou uma sobrecarga que recebe o DTO:

```java
@Transactional
public void cadastrar(CorrentistaForm form, Role role) {
    Correntista correntista = new Correntista();
    correntista.setNome(form.getNome().trim());
    cadastrar(correntista, form.getUsername().trim(), form.getPassword(), role);
}
```

Assim os controllers não precisam montar o `Correntista` na mão. A `role` é um parâmetro separado de propósito: é o **controller** que decide qual permissão usar, e não o formulário.

---

# Parte 5 — Templates

## 5.1 O padrão de cada campo

```html
<input type="text" th:field="*{nome}" required
       th:errorclass="'border-red-500 bg-red-50'"
       class="w-full border border-gray-300 rounded p-2 ...">
<p th:if="${#fields.hasErrors('nome')}" th:errors="*{nome}" class="text-red-600 text-xs mt-1"></p>
```

| Atributo | O que faz |
|---|---|
| `th:field="*{nome}"` | Gera `name="nome"`, `id="nome"` e `value="..."` com o que o usuário digitou. É o que faz o form voltar preenchido depois de um erro. |
| `th:errorclass` | Acrescenta essas classes **só se o campo tiver erro**: borda vermelha e fundo rosado. Só funciona junto com `th:field`. |
| `#fields.hasErrors('nome')` | `true` se o campo `nome` tem algum erro no `BindingResult`. |
| `th:errors="*{nome}"` | Escreve a(s) mensagem(ns) do campo. Se houver mais de uma, separa com `<br/>`. |

> ⚠️ **Por que as aspas simples em `th:errorclass="'border-red-500 bg-red-50'"`?** O valor do `th:errorclass` é uma **expressão** do Thymeleaf. Uma palavra só (`th:errorclass="erro"`) é aceita como texto literal, mas duas classes separadas por espaço não são uma expressão válida, e a página quebra com erro 500 ("Could not parse as expression"). As aspas simples transformam o valor num texto literal. Esse erro apareceu nos testes e foi corrigido.

## 5.2 `novalidate` nos formulários

```html
<form th:action="@{/contas}" th:object="${contaForm}" method="post" novalidate>
```

Os inputs têm `required`, `min`, `max` e `type="email"`. Com isso, o **navegador** valida antes de enviar, mostra um balão próprio e **não envia o form**. Ou seja, as mensagens do servidor nunca apareceriam para quem usa a tela normalmente.

O `novalidate` desliga só a validação do navegador. Os atributos continuam no HTML, ajudando no teclado do celular e na acessibilidade, mas quem decide e mostra os erros é o servidor. É isso que o RNF pede, e é o que de fato protege o sistema, já que a validação do navegador pode ser burlada.

## 5.3 Campos de senha

```html
<input type="password" name="password" required
       th:classappend="${#fields.hasErrors('password')} ? 'border-red-500 bg-red-50'" ...>
<p th:if="${#fields.hasErrors('password')}" th:errors="*{password}" ...></p>
```

A senha usa `name="password"`, e **não** `th:field`, porque o `th:field` escreveria a senha digitada no `value` do HTML quando a página volta com erro. Como `th:errorclass` só funciona com `th:field`, a borda vermelha é feita com `th:classappend`, que dá o mesmo efeito.

## 5.4 O que mudou em cada template

| Template | Mudanças |
|---|---|
| `auth/cadastro.html` | `th:object` passou de `${usuario}` para `${correntistaForm}`; `username` virou `th:field` com `type="email"`; mensagem embaixo de nome, email e senha; `novalidate`. O rótulo mudou de "E-mail ou CPF" para "E-mail", porque o campo agora valida formato de email. |
| `admin/correntistas/form.html` | `th:object="${correntistaForm}"`; `username` e `role` viraram `th:field`; o select de permissão ganhou a opção vazia "Selecione...", para o `@NotNull` ter o que pegar; mensagens nos 4 campos; o aviso `mensagemUsernameInvalido` no topo saiu (o erro agora aparece no campo). |
| `contas/form.html` | Mensagens em tipo, número, descrição, limite e dia de fechamento; `maxlength="6"` no número; o aviso `mensagemContaInvalida` no topo saiu. Quando o form volta com erro num cartão, o script `toggleCamposCredito()` roda no carregamento e já mostra os campos de crédito com as mensagens. |
| `transacoes/form.html` | Mensagens em descrição, valor, data e categoria (`categoria.id`), e em cada comentário existente (`comentarios[i].texto`); o campo "novo comentário" mostra `erroNovoComentario` e volta preenchido (`th:value="${param.novoComentario}"`). |
| `admin/categorias/form.html` | Mensagens em nome, natureza e ordem. O arquivo também foi convertido para `layout:decorate="~{layouts/admin(...)}"`: ele veio da `main` com o `<head>` e o header copiados à mão. |
| `contas/extrato.html` | `maxlength="255"` no input de comentário. |
| `contas/lista.html` | Passou a mostrar `mensagemSucesso` e `mensagemErro`. Antes, as mensagens que os controllers mandavam ao redirecionar para `/contas` (como "Conta não encontrada!") se perdiam. |
| `admin/correntistas/lista.html` | Passou a mostrar `mensagemSucesso` ("Correntista cadastrado com sucesso."). |

---

# Parte 6 — Erros de conversão (`messages.properties`)

**Arquivo:** `src/main/resources/messages.properties` (novo)

```properties
typeMismatch.java.math.BigDecimal=Informe um valor numérico válido
typeMismatch.java.lang.Integer=Informe um número inteiro válido
typeMismatch.java.lang.Long=Informe um número inteiro válido
typeMismatch.java.time.LocalDate=Informe uma data válida
typeMismatch=Valor inválido
```

**O problema (slide "Há um problema no campo idade"):** quando o usuário manda `valor=abc`, o erro acontece **antes** das anotações. O Spring nem consegue transformar `"abc"` num `BigDecimal`. Esse erro de **conversão** também vai para o `BindingResult`, mas com uma mensagem técnica em inglês, mais ou menos assim:

```
Failed to convert property value of type 'java.lang.String' to required type 'java.math.BigDecimal'...
```

**A solução:** o Spring procura a mensagem de um erro de conversão pelo código `typeMismatch`, do mais específico (`typeMismatch.java.math.BigDecimal`) ao mais genérico (`typeMismatch`). O `messages.properties` define essas chaves.

> **Diferença em relação ao slide:** os slides configuram um `MessageSource` na classe `main`. No Spring Boot isso não é preciso: ele carrega o `messages.properties` sozinho (`spring.messages.basename=messages`, com encoding UTF-8 por padrão).

Exemplos que caem aqui:

- `valor=abc` → "Informe um valor numérico válido";
- `data=2025-13-45` → "Informe uma data válida";
- `role=CHEFE` (enum inexistente) → "Valor inválido".

---

# Parte 7 — Correções feitas no caminho

## 7.1 Número de conta repetido entre correntistas

**Arquivo:** `services/ContaService.java`

```java
// ANTES: procurava só nas contas DO PRÓPRIO correntista
public boolean contaJaExiste(String numero, Long correntistaId) {
    return contaRepository.findByNumeroAndCorrentistaId(numero, correntistaId).isPresent();
}

// DEPOIS: procura em todas as contas
public boolean numeroJaExiste(String numero) {
    return contaRepository.findByNumero(numero).isPresent();
}
```

Na entidade, `Conta.numero` é `@Column(unique = true)`: a restrição vale para a **tabela inteira**. Se o Fred tentasse criar a conta `1001`, que é do Melquisedeque, a checagem antiga respondia "não existe" (o Fred não tem a 1001), e o `INSERT` estourava a constraint do banco com erro 500. Agora aparece "Conta existente, digite outro número".

## 7.2 Comentários maiores que a coluna

Explicado em [2.4](#24-comentario-entidade) e [4.5](#45-comentariocontroller): antes, texto com mais de 255 caracteres dava erro 500 vindo do PostgreSQL.

## 7.3 Mensagens que se perdiam

Explicado em [5.4](#54-o-que-mudou-em-cada-template): `contas/lista.html` e `admin/correntistas/lista.html` não exibiam as mensagens flash que recebiam.

---

# Mapa: formulário → regras

| Formulário | URL do POST | Classe validada | Regras |
|---|---|---|---|
| Cadastro público | `/cadastro` | `CorrentistaForm` (grupo `Default`) | nome obrigatório (até 100); email obrigatório, válido e **não repetido**; senha de 5 a 70 |
| Novo correntista (admin) | `/admin/correntistas` | `CorrentistaForm` (`Default` + `CadastroPeloAdmin`) | as mesmas, mais permissão obrigatória |
| Nova conta | `/contas` | `ContaForm` | tipo obrigatório; número obrigatório, até 6 dígitos e **não repetido**; descrição obrigatória (até 100); cartão: limite e fechamento obrigatórios, limite > 0 com 2 casas, dia de 1 a 31 |
| Nova e editar transação | `/transacoes/salvar` | `Transacao` | descrição obrigatória (até 100); valor obrigatório, > 0, com 2 casas; data obrigatória; categoria obrigatória e **existente**; cada comentário até 255 |
| Nova e editar categoria | `/admin/categorias` | `Categoria` | nome obrigatório (até 50); natureza obrigatória; ordem ≥ 1 |
| Comentário (no extrato) | `/comentarios/salvar` | — (`@RequestParam`) | texto obrigatório e até 255 (mensagem flash no topo do extrato) |
| Login | `/login` | — (Spring Security) | "Login e/ou senha inválidos" (já existia, via `${param.error}`) |

Regras em **negrito** dependem do banco e são feitas no controller com `rejectValue`.

---

# Como testar

Faça login e, em cada formulário, envie os casos abaixo. O form deve **voltar preenchido** e com a mensagem **embaixo do campo**.

| Formulário | Envie | Deve aparecer |
|---|---|---|
| `/cadastro` | tudo em branco | "Campo obrigatório!" em nome, email e senha |
| `/cadastro` | email `abc`, senha `12` | "Informe um email válido!" e "Senha deve ter entre 5 a 70 caracteres" |
| `/cadastro` | email `fred@gmail.com` | "Esse email já está em uso." |
| `/admin/correntistas/novo` | permissão "Selecione..." | "Selecione a permissão" |
| `/contas/nova` | número `12a` | "Informe um número de até 6 dígitos" |
| `/contas/nova` | número `1001`, logado como outro usuário | "Conta existente, digite outro número" |
| `/contas/nova` | Cartão de Crédito, sem limite nem fechamento | "Campo obrigatório para cartão de crédito!" nos dois |
| `/contas/nova` | cartão com limite `-5` e dia `40` | "O limite deve ser maior que zero" e "O dia de fechamento deve estar entre 1 e 31" |
| Nova transação | tudo em branco | "Campo obrigatório!" ×3 e "Selecione uma categoria" |
| Nova transação | valor `0` | "O valor deve ser maior que zero" |
| `/admin/categorias/nova` | nome vazio, sem natureza, ordem `0` | as três mensagens |

> Para testar os erros de conversão (`valor=abc`), é preciso enviar o POST por fora do navegador (curl, Postman), porque um `<input type="number">` não deixa digitar letras.

Todos esses casos foram testados com a aplicação rodando contra um banco PostgreSQL temporário.

---

# O que ficou de fora

- **Validador de CPF:** a parte IV do roteiro sugere um validador customizado de CPF, mas o dindin não tem campo de CPF. O validador customizado que o projeto usa é o `@CamposCartaoCredito`.
- **Formulário de login:** a validação dele é feita pelo Spring Security, não pelo Bean Validation. Ele já mostrava "Login e/ou senha inválidos".
- **Edição de correntista e de conta:** essas telas não existem no projeto ainda. Quando forem criadas, sigam o mesmo padrão da [Parte 4](#parte-4--controllers).
- **⚠️ Acesso às telas de admin:** não é validação, mas apareceu nos testes. O `SecurityConfig` só exige estar logado (`anyRequest().authenticated()`), então **qualquer correntista consegue abrir `/admin/**`**. A correção é adicionar `.requestMatchers("/admin/**").hasRole("ADMINISTRADOR")` antes do `.anyRequest()`.
