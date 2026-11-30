# Paginação e Ordenação na lista de contas do dindin

Roteiro de estudo e implementação baseado no material **14 - Spring Paginação e Ordenação** e na prática **BitBank.11 (Paginação de Tabelas)**, adaptado para o projeto **dindin**.

> **Como usar este roteiro:** cada passo tem três partes:
> - **📖 Entendendo:** o conceito por trás do passo. Leia antes de mexer no código.
> - **🛠️ Fazendo:** o que mudar no projeto. Assim como o professor pede, **digite o código**, não copie e cole. Depois de digitar, releia e confira se entendeu cada linha.
> - **✅ Teste:** como conferir se deu certo. Só avance quando ele passar.

---

## Sumário

- [Parte 0 — Conceitos fundamentais](#parte-0--conceitos-fundamentais)
- [Parte 1 — Paginando a lista de contas](#parte-1--paginando-a-lista-de-contas)
  - Passos 1 a 7
- [Parte 2 — Melhorias (exercícios do roteiro)](#parte-2--melhorias-exercícios-do-roteiro)
  - Passos 8 a 10
- [Checklist final](#checklist-final)
- [Glossário](#glossário)

---

# Parte 0 — Conceitos fundamentais

## Por que paginar?

Hoje a tela **Minhas Contas** busca **todas** as contas do correntista de uma vez e mostra todas numa lista só. Com 2 ou 3 contas, isso não é problema. Com 500 (pense num admin vendo um correntista com muitos cartões, ou numa tabela de transações), o problema aparece de dois jeitos:

- **no banco e no servidor:** o Hibernate traz 500 linhas e cria 500 objetos na memória, mesmo que o usuário só olhe as primeiras;
- **na tela:** uma lista enorme, difícil de ler.

**Paginar** é dividir os dados em **lotes** (páginas) e mostrar um lote por vez, com um controle para navegar entre eles:

```
« Primeira   ‹ Anterior   ...  2  [3]  4  ...   Próxima ›   Última »
```

## Paginar no banco, e não na memória

Existem duas formas de paginar, e só uma é boa:

| | Como funciona | Problema |
|---|---|---|
| **Na memória** | Busca tudo do banco e depois corta a lista em Java (`lista.subList(0, 5)`) | O banco e o Hibernate continuam trabalhando com **todas** as linhas. Não resolve nada |
| **No banco** | Pede ao banco **só** as linhas da página: "pule 10, me dê 5" | Nenhum, é o que queremos |

O material do professor resume assim: é importante que o acesso ao banco também se dê da mesma forma. O Spring Data faz a paginação **no banco**. Por baixo, ele gera um SQL com `OFFSET` e `LIMIT` (ou o equivalente do banco):

```sql
-- página 3, com 5 itens por página: pula 10 linhas e traz as próximas 5
select ... from conta where correntista_id = ? order by descricao
offset 10 rows fetch first 5 rows only
```

> **A conta do `offset`:** `offset = (número da página - 1) × tamanho`. Na página 3 com 5 itens: `(3 - 1) × 5 = 10`. Você não precisa fazer essa conta, o Spring faz.

## A API do Spring Data para paginação

**Os repositórios.** O Spring tem três interfaces de repositório, uma herdando da outra:

```
CrudRepository<T, ID>                    → save, findById, findAll, delete...
        ▲
PagingAndSortingRepository<T, ID>        → + findAll(Pageable), findAll(Sort)
        ▲
JpaRepository<T, ID>                     → + recursos da JPA (flush, delete em lote...)
```

Como os repositórios do dindin herdam de `JpaRepository`, **já têm paginação e ordenação**. O professor pergunta qual usar se quero CRUD e paginação: o `JpaRepository`, que tem tudo.

**As peças:**

| Peça | O que é | Exemplo |
|---|---|---|
| `Pageable` | O **pedido**: qual página e quantos itens por página (e, opcionalmente, a ordenação) | "me dê a página 0, com 5 itens" |
| `PageRequest` | A classe que **cria** um `Pageable` | `PageRequest.of(0, 5)` |
| `Sort` | A **ordenação** | `Sort.by("descricao")` |
| `Page<T>` | A **resposta**: os itens da página **mais** as informações da paginação | `getContent()`, `getTotalPages()`, `getTotalElements()`, `getNumber()` |

**Como criar um método paginado.** Nos métodos que você mesmo escreve no repositório (como o `findByCorrentista`), basta **acrescentar um parâmetro `Pageable`** e trocar o retorno para `Page<T>`. Para ordenação sem paginação, o parâmetro seria um `Sort`.

```java
List<Conta> findByCorrentista(Correntista c);                     // sem paginação
Page<Conta> findByCorrentista(Correntista c, Pageable pageable);   // com paginação
```

O Spring entende o `Pageable` sozinho e acrescenta o `offset`/`limit` e o `order by` na consulta.

## `Page`, `Slice` ou `List`?

Um método paginado pode devolver três tipos:

| Retorno | O que traz | Custo |
|---|---|---|
| `Page<T>` | Os itens **e o total** de itens e de páginas | **Duas** consultas: a dos dados e um `select count(*)` |
| `Slice<T>` | Os itens e se **existe** uma próxima página (`hasNext()`) | Uma consulta (ele pede 1 item a mais para saber se tem próxima) |
| `List<T>` | Só os itens | Uma consulta |

Para o paginador com "Última página" e números (`1 2 3 ... 8`), **precisamos saber o total**, então usamos `Page`. O `Slice` serve para telas do tipo "carregar mais" ou rolagem infinita, em que não se mostra o total.

## Página 0 × página 1

O Spring conta as páginas **a partir de 0**: `PageRequest.of(0, 5)` é a primeira página. Para o usuário, a primeira página é a **1**, e é isso que vai aparecer na URL (`/contas?page=1`) e no paginador.

Por isso o controller faz `page - 1` ao criar o `PageRequest`, e `getNumber() + 1` ao montar o paginador. É o mesmo que o roteiro do professor faz.

## Por que ordenar é obrigatório na paginação

Sem `order by`, o banco **não garante** a ordem das linhas. Ele pode devolver as linhas numa ordem diferente a cada consulta. Com paginação, isso faz uma conta aparecer em duas páginas e outra não aparecer em nenhuma.

Por isso, sempre que paginar, **ordene** por algum critério. Na lista de contas, vamos ordenar pela **descrição**.

## O que muda em relação ao roteiro do BitBank

| Roteiro (BitBank) | dindin | Por quê |
|---|---|---|
| Pagina a lista de **todos** os correntistas, com o `findAll(Pageable)` que já existe | Pagina as contas **de um correntista**: criamos `findByCorrentista(..., Pageable)` no repositório | A lista de contas é filtrada pelo dono. É o caso dos slides: "para criar um método próprio com paginação, apenas acrescente um parâmetro do tipo `Pageable`" |
| Interface `Service` genérica | `ContaService` direto | O dindin não usa interface de serviço |
| Paginador com classes do **Bootstrap** (`pagination`, `page-item`) | Classes do **Tailwind** | É o CSS que o dindin usa |
| `th:replace="fragments/paging :: ..."` | `th:replace="~{fragments/paging :: ...}"` | Na versão do Thymeleaf do projeto, a forma sem `~{}` está obsoleta |
| Link montado concatenando Strings: `'/'+${resourcePath} + '?' + 'page=' + ...` | `@{${resourcePath}(page=..., size=...)}` | O Thymeleaf monta o `?` e o `&` sozinho |
| `th:classappend="${page == currentPage} ? 'active'"` | `${p == navPage.currentPage}` | No roteiro, `currentPage` sozinho não existe dentro do fragment: precisa ser `navPage.currentPage` |
| A mesma URL lista sempre a mesma coisa | O template `contas/lista.html` é usado por **duas** URLs: `/contas` e `/admin/correntista/{id}/contas` | O `resourcePath` do paginador precisa mudar conforme a URL (Passo 9) |
| Tamanho padrão 3 | Tamanho padrão 5 | Apenas preferência. Para testar com poucas contas, use `?size=1` |

---

# Parte 1 — Paginando a lista de contas

## Passo 1 — Vendo o SQL no console

### 📖 Entendendo

Antes de paginar, vale ligar o log de SQL do Hibernate. Assim você **vê** a diferença: antes, uma consulta trazendo todas as contas; depois, uma consulta com `offset`/`fetch first` e um `count`.

| Propriedade | O que faz |
|---|---|
| `spring.jpa.show-sql=true` | Mostra no console cada SQL executado |
| `spring.jpa.properties.hibernate.format_sql=true` | Quebra o SQL em várias linhas, para ficar legível |
| `logging.level.org.hibernate.orm.jdbc.bind=trace` | Mostra os **valores** que preenchem os `?` do SQL |

> **Diferença dos slides:** os slides usam `org.hibernate.type` para ver os parâmetros. Essa era a configuração do Hibernate 5. O projeto usa o Hibernate 7, em que essa informação mudou para `org.hibernate.orm.jdbc.bind`.

### 🛠️ Fazendo

No **`application.properties`**, acrescente:

```properties
# Mostra o SQL gerado pelo Hibernate (desligue quando terminar de estudar)
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
logging.level.org.hibernate.orm.jdbc.bind=trace
```

### ✅ Teste

Reinicie o app, faça login como `fred@gmail.com` e abra **Minhas Contas**. No console, procure o `select ... from conta ... where correntista_id=?`. Repare que ele **não** tem `offset` nem `order by`: traz todas as contas, em qualquer ordem.

> O log fica bem "barulhento". Quando terminar o roteiro, apague ou comente essas três linhas.

---

## Passo 2 — O repositório: métodos com `Pageable`

### 📖 Entendendo

No roteiro do BitBank, o repositório **não muda**, porque a lista é de **todos** os correntistas e o `findAll(Pageable)` já vem pronto do `JpaRepository`.

No dindin a lista é das contas **de um correntista**, buscada por métodos que **você** escreveu: `findByCorrentista` (Minhas Contas) e `findByCorrentistaId` (admin vendo as contas de alguém). Esses métodos precisam ganhar a versão paginada.

Como mostram os slides, basta:
1. **acrescentar** um parâmetro `Pageable`;
2. trocar o retorno de `List<Conta>` para `Page<Conta>`.

O Spring Data continua gerando a consulta a partir do nome do método. O `Pageable` só acrescenta o `order by`, o `offset`/`limit` e o `count`.

> **Cuidado com o import:** `Page` e `Pageable` são do pacote **`org.springframework.data.domain`**. A IDE pode sugerir `java.awt.print.Pageable`, que é de impressão e não tem nada a ver.

### 🛠️ Fazendo

Em **`repository/ContaRepository.java`**, troque os dois métodos de lista:

```java
Page<Conta> findByCorrentista(Correntista correntista, Pageable pageable);

Page<Conta> findByCorrentistaId(Long id, Pageable pageable);
```

Imports:

```java
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
```

> **Por que trocar, e não criar outros?** As versões com `List` só são usadas nessas duas telas, que vão ser paginadas. Manter as duas versões deixaria código sem uso. Os outros métodos (`findByNumero`, `findByNumeroAndCorrentistaId`) não mudam.

---

## Passo 3 — O serviço

### 📖 Entendendo

O `ContaService` só repassa a chamada ao repositório. Ele recebe o `Pageable` do controller e devolve o `Page<Conta>`. É o mesmo que o professor faz no `CorrentistaService`.

### 🛠️ Fazendo

Em **`services/ContaService.java`**, troque os dois métodos:

```java
public Page<Conta> findByCorrentista(Correntista correntista, Pageable pageable) {
    return contaRepository.findByCorrentista(correntista, pageable);
}

public Page<Conta> findByCorrentistaId(Long id, Pageable pageable) {
    return contaRepository.findByCorrentistaId(id, pageable);
}
```

Com os mesmos imports de `Page` e `Pageable`.

Neste ponto o projeto **para de compilar**, porque o `ContaController` e o `AdminController` ainda chamam os métodos sem o `Pageable`. Os Passos 5 e 9 corrigem isso.

---

## Passo 4 — As classes `NavPage` e `NavPageBuilder`

### 📖 Entendendo

O paginador no template precisa de **4 informações**:

| Campo | Significado | De onde vem no `Page` |
|---|---|---|
| `currentPage` | Página atual, **começando em 1** | `page.getNumber() + 1` |
| `totalItems` | Total de contas (de todas as páginas) | `page.getTotalElements()` |
| `totalPages` | Total de páginas | `page.getTotalPages()` |
| `pageSize` | Itens por página | o `size` pedido |

O `Page` do Spring já tem tudo isso. A `NavPage` do professor existe por dois motivos:
- **converte** a página para começar em 1, que é o que o usuário vê. Assim o template não precisa ficar fazendo `+ 1`;
- **junta** as 4 informações num objeto só, que vai para o template com um nome só (`navPage`).

O `NavPageBuilder` é quem **cria** a `NavPage`. Não é uma classe do Spring: é do roteiro. Ele deixa a criação num lugar só e com um nome que explica o que faz.

As classes ficam num pacote **`ui`** (*user interface*), porque servem à tela, e não ao negócio nem ao banco.

> **E o Lombok?** O dindin já usa Lombok, então a `NavPage` pode ter `@Data` e `@AllArgsConstructor` em vez de getters e construtor escritos à mão. O resultado é o mesmo.

### 🛠️ Fazendo

Crie o pacote **`br.edu.ifpb.pweb2.dindin.ui`** com as duas classes.

**`ui/NavPage.java`**

```java
@Data
@AllArgsConstructor
public class NavPage {
    private int currentPage;   // página atual, começando em 1
    private long totalItems;   // total de itens em todas as páginas
    private int totalPages;    // total de páginas
    private int pageSize;      // itens por página
}
```

**`ui/NavPageBuilder.java`**

```java
public class NavPageBuilder {

    public static NavPage newNavPage(int currentPage, long totalItems, int totalPages, int pageSize) {
        return new NavPage(currentPage, totalItems, totalPages, pageSize);
    }
}
```

> **Por que `static`?** O método não guarda nenhum estado. Ele só recebe os valores e devolve a `NavPage`. Com `static`, você chama direto pela classe, `NavPageBuilder.newNavPage(...)`, sem precisar de `new NavPageBuilder()`.

---

## Passo 5 — O controller: recebendo `page` e `size`

### 📖 Entendendo

A página e o tamanho chegam como **parâmetros da URL** (a *query string*, depois do `?`):

```
/contas?page=2&size=5      → página 2, com 5 contas por página
/contas                    → sem parâmetros: usa os valores padrão
```

- **`@RequestParam(defaultValue = "1") int page`:** liga o parâmetro `page` da URL ao parâmetro do método. Se a URL não tiver `page`, usa `1`. É isso que faz o link "Minhas Contas" do header (`/contas`, sem parâmetros) continuar funcionando.
- **`PageRequest.of(página, tamanho, ordenação)`:** cria o `Pageable`. A página é `page - 1`, porque o Spring começa em 0.
- **`Sort.by("descricao")`:** ordena pela propriedade `descricao` da entidade `Conta`. Atenção: é o nome do **atributo Java**, e não da coluna no banco. Por padrão é crescente (A→Z). Para decrescente: `Sort.by("descricao").descending()`.
- **O que vai para o template:**
  - `contas` agora é um `Page<Conta>`, e não mais uma `List<Conta>`. Como `Page` também é percorrível (`Iterable`), o `th:each` do template **não muda**, igual ao que o roteiro observa.
  - `navPage` leva as 4 informações para o paginador.

**Protegendo contra valores inválidos.** Alguém pode digitar `/contas?page=0` ou `?page=-3`. O `PageRequest.of` não aceita página negativa e lança uma exceção, que vira um erro 500. Por isso usamos `Math.max(page, 1)`: qualquer valor menor que 1 vira 1. Do mesmo jeito, limitamos o `size`. Sem limite, alguém poderia pedir `?size=1000000` e anular a paginação.

### 🛠️ Fazendo

Em **`controller/ContaController.java`**, troque o `listaContas`:

```java
@GetMapping
public String listaContas(Principal principal, Model model,
                          @RequestParam(defaultValue = "1") int page,
                          @RequestParam(defaultValue = "5") int size) {
    Correntista correntista = usuarioService.findByUsername(principal.getName());

    // evita página < 1 e tamanhos absurdos vindos da URL
    page = Math.max(page, 1);
    size = Math.min(Math.max(size, 1), 50);

    // o Spring conta as páginas a partir de 0, o usuário a partir de 1
    Pageable paging = PageRequest.of(page - 1, size, Sort.by("descricao"));
    Page<Conta> pageContas = contaService.findByCorrentista(correntista, paging);

    NavPage navPage = NavPageBuilder.newNavPage(pageContas.getNumber() + 1,
            pageContas.getTotalElements(), pageContas.getTotalPages(), size);

    model.addAttribute("contas", pageContas);
    model.addAttribute("navPage", navPage);
    return "contas/lista";
}
```

Imports novos:

```java
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.RequestParam;

import br.edu.ifpb.pweb2.dindin.ui.NavPage;
import br.edu.ifpb.pweb2.dindin.ui.NavPageBuilder;
```

Se o `import java.util.List` ficar sem uso, apague.

> **Outra forma (para saber que existe):** o Spring MVC consegue receber o `Pageable` pronto como parâmetro do método, com `@PageableDefault(size = 5, sort = "descricao") Pageable paging`. Só que ele usa a página **começando em 0** na URL (`?page=0` é a primeira). Seguimos o roteiro, que monta o `PageRequest` à mão e deixa a URL começando em 1.

### ✅ Teste

Com o `AdminController` ainda sem compilar, faça este teste **depois do Passo 9**, ou comente temporariamente o método `acessarContadeCorrentista`.

1. Login como `fred@gmail.com`. O Fred tem 2 contas.
2. Abra `http://localhost:8080/contas?size=1`. Deve aparecer **só uma** conta.
3. Abra `http://localhost:8080/contas?size=1&page=2`. Deve aparecer **a outra**.
4. No console, procure as duas consultas:
   - a dos dados, agora com `order by ... descricao` e `offset ? rows fetch first ? rows only`;
   - um `select count(...) from conta ...`. É o custo extra do `Page` que os slides mencionam.

---

## Passo 6 — O fragment do paginador

### 📖 Entendendo

O controle de navegação será um **fragment** do Thymeleaf, reaproveitável em qualquer tabela. É o mesmo conceito dos fragments do header.

O roteiro cria **dois** fragments no arquivo `fragments/paging.html`:

**1. `paginator(resourcePath, navPage)`: o controle inteiro.**
- `resourcePath`: a URL da lista que está sendo paginada, por exemplo `'/contas'`. É ela que recebe o `?page=...&size=...`.
- `navPage`: o objeto do Passo 4.

**2. `page(pageNum, pageSize, label, tooltip, resourcePath)`: um único link de página.**
- `pageNum`: para qual página o link leva.
- `label`: o texto que aparece (`«`, `Anterior`, `3`...).
- `tooltip`: o texto que aparece ao passar o mouse (`title`).
- Só o `paginator` usa esse fragment. Os templates usam só o `paginator`.

**A lógica do paginador:**

```
«  ‹  ...  [atual-2] [atual-1] [ATUAL] [atual+1] [atual+2]  ...  ›  »
```

| Item | Quando fica desativado / aparece |
|---|---|
| `«` Primeira e `‹` Anterior | desativados na página 1 (não há para onde voltar) |
| `...` da esquerda | aparece se existem páginas escondidas antes da janela (`currentPage - 2 > 1`) |
| Números | uma "janela" de até 5 números: 2 antes e 2 depois da atual, sem passar de 1 nem do total |
| `...` da direita | aparece se existem páginas escondidas depois da janela |
| `›` Próxima e `»` Última | desativados na última página |

**`#numbers.sequence(início, fim)`** gera a sequência de números da janela, por exemplo `#numbers.sequence(2, 6)` → `2, 3, 4, 5, 6`. O `th:each` percorre essa sequência criando um link para cada número.

**Desativar um link com Tailwind.** No Bootstrap do roteiro, a classe `disabled` faz isso sozinha. No Tailwind, usamos duas classes:
- `pointer-events-none`: o elemento (e o link dentro dele) **para de receber cliques**;
- `opacity-40`: deixa o item "apagado", para o usuário ver que está desativado.

A página atual recebe `bg-brand-purple text-white`, para destacar.

**O link com `@{...}`.** O roteiro monta a URL concatenando Strings: `'/' + resourcePath + '?' + 'page=' + ...`. O Thymeleaf faz isso melhor:

```html
th:href="@{${resourcePath}(page=${pageNum}, size=${pageSize})}"
```

- `${resourcePath}` é a base da URL, por exemplo `/contas`;
- o que fica entre parênteses vira a query string. O Thymeleaf coloca o `?` e o `&` sozinho: `/contas?page=2&size=5`.

### 🛠️ Fazendo

Crie **`templates/fragments/paging.html`**:

```html
<!DOCTYPE html>
<html lang="pt-BR" xmlns:th="http://www.thymeleaf.org">
<body>

    <!-- Controle de paginação. Uso: th:replace="~{fragments/paging :: paginator('/contas', ${navPage})}" -->
    <nav th:fragment="paginator(resourcePath, navPage)" th:if="${navPage.totalPages > 0}"
        aria-label="Paginador" class="flex justify-center mt-4">
        <ul class="flex items-center gap-1 text-sm">

            <li th:classappend="${navPage.currentPage == 1} ? 'pointer-events-none opacity-40'">
                <a th:replace="~{fragments/paging :: page(1, ${navPage.pageSize}, '«', 'Primeira página', ${resourcePath})}"></a>
            </li>
            <li th:classappend="${navPage.currentPage == 1} ? 'pointer-events-none opacity-40'">
                <a th:replace="~{fragments/paging :: page(${navPage.currentPage - 1}, ${navPage.pageSize}, '‹ Anterior', 'Página anterior', ${resourcePath})}"></a>
            </li>

            <li th:if="${navPage.currentPage - 2 > 1}" class="px-2 text-gray-400">...</li>

            <li th:each="p : ${#numbers.sequence(
                        navPage.currentPage > 2 ? navPage.currentPage - 2 : 1,
                        navPage.currentPage + 2 < navPage.totalPages ? navPage.currentPage + 2 : navPage.totalPages)}"
                th:classappend="${p == navPage.currentPage} ? 'pointer-events-none bg-brand-purple text-white rounded'">
                <a th:replace="~{fragments/paging :: page(${p}, ${navPage.pageSize}, ${p}, 'Página ' + ${p}, ${resourcePath})}"></a>
            </li>

            <li th:if="${navPage.currentPage + 2 < navPage.totalPages}" class="px-2 text-gray-400">...</li>

            <li th:classappend="${navPage.currentPage == navPage.totalPages} ? 'pointer-events-none opacity-40'">
                <a th:replace="~{fragments/paging :: page(${navPage.currentPage + 1}, ${navPage.pageSize}, 'Próxima ›', 'Próxima página', ${resourcePath})}"></a>
            </li>
            <li th:classappend="${navPage.currentPage == navPage.totalPages} ? 'pointer-events-none opacity-40'">
                <a th:replace="~{fragments/paging :: page(${navPage.totalPages}, ${navPage.pageSize}, '»', 'Última página', ${resourcePath})}"></a>
            </li>
        </ul>
    </nav>

    <!-- Um link de página. Usado só pelo paginator acima. -->
    <a th:fragment="page(pageNum, pageSize, label, tooltip, resourcePath)"
        th:href="@{${resourcePath}(page=${pageNum}, size=${pageSize})}"
        th:title="${tooltip}" th:text="${label}"
        class="block px-3 py-1.5 rounded border border-gray-300 hover:bg-gray-100">1</a>

</body>
</html>
```

> **Repare no `th:classappend` da página atual:** ela também recebe `pointer-events-none`, porque não faz sentido clicar na página em que você já está.

> **Por que o `th:if="${navPage.totalPages > 0}"`?** Se o correntista não tiver nenhuma conta, `totalPages` é 0 e não há o que paginar. O paginador some. No Passo 8 vamos melhorar essa condição.

---

## Passo 7 — Usando o paginador na lista de contas

### 📖 Entendendo

Basta chamar o fragment `paginator` logo **depois** da lista, passando a URL da lista e o `navPage`. É o passo 7 do roteiro.

O `th:each="con : ${contas}"` **continua igual**: o `Page<Conta>` é percorrido como a `List<Conta>` era.

E o `${contas.empty}` da mensagem "Nenhuma conta cadastrada"? Também continua funcionando, porque o `Page` tem o método `isEmpty()`.

### 🛠️ Fazendo

Em **`templates/contas/lista.html`**, logo depois do `</div>` que fecha a caixa branca da lista (depois do parágrafo "Nenhuma conta cadastrada."), acrescente:

```html
<nav th:replace="~{fragments/paging :: paginator('/contas', ${navPage})}"></nav>
```

Ele deve ficar **dentro** do `<main layout:fragment="conteudo">`. Lembre do estudo de layouts: o que fica fora do `layout:fragment` é descartado.

### ✅ Teste da Parte 1

1. Reinicie o app e faça login como `fred@gmail.com`.
2. Abra `http://localhost:8080/contas?size=1`. Deve aparecer uma conta e, embaixo, o paginador com `« ‹ Anterior 1 2 Próxima › »`. O `1` destacado, `«` e `‹ Anterior` apagados.
3. Clique em **2** ou em **Próxima**. A outra conta aparece, o `2` fica destacado e agora `Próxima ›` e `»` ficam apagados.
4. Passe o mouse num link: aparece o *tooltip* (`Página 2`, `Última página`...).
5. Abra `/contas?page=-5` e `/contas?page=abc`:
   - o `-5` deve mostrar a página 1, graças ao `Math.max`;
   - o `abc` dá erro **400**, porque não é um número. É o Spring recusando o parâmetro antes de chegar ao seu código.

> **Para ver mais páginas:** crie algumas contas pelo botão "+ Nova Conta", ou use `?size=1`. Com 6 contas e `size=1`, dá para ver o `...` aparecer.

---

# Parte 2 — Melhorias (exercícios do roteiro)

Os passos a seguir respondem às perguntas e exercícios do final da prática BitBank.11.

## Passo 8 — Esconder o paginador quando só existe uma página

### 📖 Entendendo

É a pergunta 9 do roteiro: *se a tabela possui menos de 5 elementos, o paginador ainda aparece? Como resolver?*

Sim, aparece. Com 2 contas e `size=5`, existe **1** página, e o `th:if="${navPage.totalPages > 0}"` é verdadeiro. O resultado é um paginador inútil: `« ‹ 1 › »`, com tudo apagado.

A solução é mostrar o paginador só quando houver **mais de uma** página.

### 🛠️ Fazendo

Em **`fragments/paging.html`**, troque a condição do `<nav>`:

```html
th:if="${navPage.totalPages > 1}"
```

### ✅ Teste

- `/contas` (Fred, 2 contas, `size=5`): **sem** paginador.
- `/contas?size=1`: **com** paginador.

---

## Passo 9 — Paginando também a visão do admin

### 📖 Entendendo

O template `contas/lista.html` é usado por **duas** URLs:

| URL | Quem usa | Controller |
|---|---|---|
| `/contas` | o correntista, vendo as próprias contas | `ContaController.listaContas` |
| `/admin/correntista/{id}/contas` | o admin, vendo as contas de alguém | `AdminController.acessarContadeCorrentista` |

Por isso o `resourcePath` **não pode** ser sempre `'/contas'`. Se fosse, o admin vendo as contas do Fred clicaria em "Próxima" e cairia nas **próprias** contas.

O template já sabe em qual das duas situações está: o admin manda o atributo `usuarioSendoVisualizado`, e o `/contas` não manda. Usamos isso para escolher o caminho.

**`th:with`** cria uma variável local no template (como já usamos no header). Criamos a variável `caminho` no `<main>`, e tudo dentro dele pode usá-la:

```html
th:with="caminho=${usuarioSendoVisualizado != null
                  ? '/admin/correntista/' + usuarioSendoVisualizado.id + '/contas'
                  : '/contas'}"
```

### 🛠️ Fazendo

1. Em **`controller/AdminController.java`**, troque o `acessarContadeCorrentista`. É a mesma ideia do Passo 5, com o `findByCorrentistaId`:

```java
@GetMapping("correntista/{id}/contas")
public String acessarContadeCorrentista(@PathVariable("id") Long idCorrentista, Model model,
                                        @RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "5") int size) {
    Correntista usuarioVisualizado = usuarioService.findById(idCorrentista);

    page = Math.max(page, 1);
    size = Math.min(Math.max(size, 1), 50);

    Pageable paging = PageRequest.of(page - 1, size, Sort.by("descricao"));
    Page<Conta> pageContas = contaService.findByCorrentistaId(idCorrentista, paging);

    NavPage navPage = NavPageBuilder.newNavPage(pageContas.getNumber() + 1,
            pageContas.getTotalElements(), pageContas.getTotalPages(), size);

    model.addAttribute("contas", pageContas);
    model.addAttribute("navPage", navPage);
    model.addAttribute("usuarioSendoVisualizado", usuarioVisualizado);
    return "contas/lista";
}
```

Com os mesmos imports do Passo 5.

2. Em **`templates/contas/lista.html`**, acrescente o `th:with` na tag `<main>`:

```html
<main layout:fragment="conteudo" class="max-w-4xl mx-auto p-6"
    th:with="caminho=${usuarioSendoVisualizado != null
                      ? '/admin/correntista/' + usuarioSendoVisualizado.id + '/contas'
                      : '/contas'}">
```

3. No paginador do Passo 7, troque `'/contas'` pela variável:

```html
<nav th:replace="~{fragments/paging :: paginator(${caminho}, ${navPage})}"></nav>
```

> **Repetição no controller:** as linhas de `page`/`size`/`PageRequest`/`NavPage` ficaram iguais nos dois controllers. Numa próxima melhoria, dá para levar isso para um método auxiliar, por exemplo no próprio `NavPageBuilder`, que receba o `Page` e monte a `NavPage` sozinho. O roteiro sugere isso no exercício 14: "aplique a solução, já em forma de componente".

### ✅ Teste

1. Login como `melquisedeque@gmail.com` (admin) → Painel Admin → **Ver Contas** do Fred.
2. Acrescente `?size=1` na URL e navegue. Os links devem continuar em `/admin/correntista/3/contas?page=...`, mostrando as contas do **Fred**.

---

## Passo 10 — O usuário escolhe quantos itens por página

### 📖 Entendendo

É o exercício 13 do roteiro: um `<select>` acima e à direita da lista, com as opções 5, 10, 15 ou 25.

A ideia é um **formulário GET** com um campo `size`:
- ao escolher uma opção, o formulário é enviado para a própria lista, por exemplo `/contas?size=10`;
- como o `page` não vai junto, o controller usa o padrão `1`. Isso é o que queremos: ao mudar o tamanho, as páginas mudam, e voltar para a primeira evita cair numa página que não existe mais.

Detalhes:
- **`onchange="this.form.submit()"`:** um pouco de JavaScript que envia o formulário assim que o usuário muda a opção, sem precisar de botão.
- **`${ {5, 10, 15, 25} }`:** cria uma lista direto na expressão. As chaves de dentro são a lista; as de fora são o `${...}`.
- **`th:selected`:** deixa marcada a opção igual ao tamanho atual.
- **E o CSRF?** Formulários **GET** não levam token CSRF, nem precisam: GET só **lê** dados, não altera nada. O CSRF protege POST, PUT e DELETE.

### 🛠️ Fazendo

Em **`templates/contas/lista.html`**, logo antes da caixa branca da lista (o `<div class="bg-white border ...">`), acrescente:

```html
<form th:action="@{${caminho}}" method="get" class="flex justify-end items-center gap-2 mb-2 text-sm">
    <label for="size" class="text-gray-600">Itens por página</label>
    <select id="size" name="size" onchange="this.form.submit()"
        class="border border-gray-300 rounded p-1 bg-white">
        <option th:each="s : ${ {5, 10, 15, 25} }" th:value="${s}" th:text="${s}"
            th:selected="${s == navPage.pageSize}">5</option>
    </select>
</form>
```

> O formulário usa a variável `caminho` do Passo 9. Por isso funciona tanto em `/contas` quanto na visão do admin.

### ✅ Teste

1. Em **Minhas Contas**, troque para **10**. A URL deve virar `/contas?size=10`, e o select deve continuar mostrando 10.
2. Navegue pelas páginas. O `size` escolhido deve continuar nos links do paginador, porque o `navPage.pageSize` é passado para cada link.

---

## Checklist final

- [ ] `application.properties` com o log de SQL (e removido depois do estudo)
- [ ] `ContaRepository`: `findByCorrentista` e `findByCorrentistaId` com `Pageable`, devolvendo `Page<Conta>`
- [ ] `ContaService`: os mesmos dois métodos repassando o `Pageable`
- [ ] Pacote `ui` com `NavPage` e `NavPageBuilder`
- [ ] `ContaController.listaContas` com `page`/`size`, `PageRequest` ordenado por `descricao` e `navPage` no Model
- [ ] `fragments/paging.html` com os fragments `paginator` e `page`
- [ ] `contas/lista.html` usando o `paginator`
- [ ] Paginador escondido quando só há uma página (`totalPages > 1`)
- [ ] `AdminController` paginado e `caminho` dinâmico no template
- [ ] Select de itens por página

---

## Glossário

| Termo | Significado |
|---|---|
| **Paginação** | Dividir um conjunto grande de dados em partes (páginas) e mostrar uma por vez |
| **`Pageable`** | O pedido de paginação: número da página, tamanho e ordenação |
| **`PageRequest`** | Classe que cria um `Pageable`: `PageRequest.of(página, tamanho, sort)` |
| **`Sort`** | A ordenação: `Sort.by("campo")`, `.ascending()`, `.descending()` |
| **`Page<T>`** | Resultado paginado com os itens e os totais. Faz um `count` extra |
| **`Slice<T>`** | Resultado paginado só com os itens e se existe próxima página. Sem `count` |
| **`OFFSET` / `LIMIT`** | Comandos SQL para pular linhas e limitar quantas voltam. É assim que o banco pagina |
| **Query string** | A parte da URL depois do `?`, com os parâmetros: `?page=2&size=5` |
| **`@RequestParam`** | Liga um parâmetro da URL a um parâmetro do método do controller |
| **`NavPage`** | Classe do roteiro com as 4 informações que o paginador precisa |
| **`#numbers.sequence`** | Função do Thymeleaf que gera uma sequência de números: `sequence(1, 5)` → 1, 2, 3, 4, 5 |
| **`th:with`** | Cria uma variável local no template |
| **`pointer-events-none`** | Classe do Tailwind que faz o elemento ignorar cliques |

---

## Ficou de fora (pode ser o próximo passo)

- **Paginar o extrato (transações):** é o exercício 12 do roteiro. O `TransacaoRepository` ganharia um `Page<Transacao> findByConta(Conta conta, Pageable pageable)`, e o `extratoConta` passaria a mandar o `Page<Transacao>` e o `navPage`. Cuidado: o saldo e o total investido são calculados com **todas** as transações (`conta.calcularSaldo()`), e não só com as da página. Eles devem continuar assim.
- **Ordenar clicando no cabeçalho:** receber também um parâmetro `sort` na URL (por exemplo `?sort=numero`) e usar no `Sort.by(...)`. Valide o valor contra uma lista de campos permitidos, para o usuário não ordenar por qualquer coisa.
- **Excluir a última conta de uma página:** depois de excluir, o `deletarConta` volta para `/contas`, ou seja, para a página 1. Se quiser voltar para a mesma página, é preciso mandar o `page` junto no formulário de exclusão.
- **Paginar as outras tabelas:** a lista de correntistas e a de categorias do admin. É o exercício 14 do roteiro. Com o fragment pronto, só muda o controller e uma linha no template.
