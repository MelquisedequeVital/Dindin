# Spring Security no dindin — Autenticação e Autorização

Roteiro de estudo e implementação baseado nas práticas **BitBank.09 (Autenticação)** e **BitBank.10/11 (Autorização)**, adaptado para o projeto **dindin**.

> **Como usar este roteiro:** cada passo tem três partes:
> - **📖 Entendendo:** o conceito por trás do passo. Leia antes de mexer no código.
> - **🛠️ Fazendo:** o que mudar no projeto. Assim como o professor pede, **digite o código**, não copie e cole. Depois de digitar, releia e confira se entendeu cada linha.
> - **✅ Teste:** como conferir se deu certo. Só avance quando ele passar.

---

## Sumário

- [Parte 0 — Conceitos fundamentais](#parte-0--conceitos-fundamentais)
- [Parte 1 — Autenticação (BitBank.09)](#parte-1--autenticação-bitbank09)
  - Passos 1 a 10
- [Parte 2 — Autorização (BitBank.10/11)](#parte-2--autorização-bitbank1011)
  - Passos 11 a 14
- [Checklist final](#checklist-final)
- [Glossário](#glossário)

---

# Parte 0 — Conceitos fundamentais

Antes de começar, vale entender **o que** o Spring Security faz e **como** ele se encaixa na aplicação.

## Autenticação × Autorização

São duas perguntas diferentes, e o Spring Security responde as duas:

| | Pergunta | No dindin |
|---|---|---|
| **Autenticação** | *Quem é você?* | O usuário digita e-mail e senha e o sistema confere se batem com o banco |
| **Autorização** | *O que você pode fazer?* | Só um `ROLE_ADMINISTRADOR` entra no `/admin/**` |

A autenticação sempre vem primeiro: não dá para saber o que alguém pode fazer sem saber quem ele é. Por isso a Parte 1 deste roteiro é autenticação e a Parte 2 é autorização.

## Como o dindin faz isso hoje (e por que trocar)

Hoje o dindin tem uma autenticação **feita à mão**:

- O `AuthController` recebe o login, confere a senha com o `PasswordUtil` e guarda o `Correntista` na sessão HTTP (`session.setAttribute("usuarioLogado", ...)`).
- O `AuthInterceptor` roda antes de cada requisição. Se não houver `usuarioLogado` na sessão, ele manda o usuário para `/`.
- O `AdminInterceptor` faz o mesmo para `/admin/**`, conferindo `isAdmin()`.

Funciona, mas tudo depende de você ter lembrado de cada detalhe. Por exemplo:
- o campo `bloqueado` existe, mas **ninguém confere**, então um usuário bloqueado consegue logar;
- não há proteção contra **CSRF** (explicado no Passo 7);
- cada nova regra de acesso exige mexer nos interceptors.

O Spring Security é um framework **testado e padronizado** que resolve tudo isso com configuração.

## Como o Spring Security funciona por dentro: a cadeia de filtros

Toda requisição HTTP, antes de chegar ao seu controller, passa por uma **cadeia de filtros** (*Security Filter Chain*). Cada filtro tem uma responsabilidade:

```
Navegador ──► [filtro CSRF] ──► [filtro de login] ──► [filtro de logout] ──► [filtro de autorização] ──► Controller
                   │                   │                      │                        │
             confere o token    processa o POST       processa o POST         a URL exige login?
              do formulário       de /login             de /logout            o perfil permite?
```

- Ele age **antes** do Spring MVC. Por isso substitui os interceptors: o usuário sem permissão nem chega ao controller.
- Você não escreve esses filtros, só **configura** o comportamento deles (Passo 5).

## As peças da autenticação

Quando alguém envia o formulário de login, estas peças trabalham juntas:

```
 POST /login (username, password)
        │
        ▼
 AuthenticationProvider ──────► UserDetailsService ──────► banco (users / authorities)
 (DaoAuthenticationProvider)     "me dê o usuário X"        devolve senha-hash, enabled, roles
        │
        ▼
 PasswordEncoder
 "a senha digitada bate com o hash?"
        │
   sim ─┴─ não
    │        └─► volta para /login?error
    ▼
 Usuário autenticado → guardado no SecurityContext (associado à sessão)
```

| Peça | O que faz | O que usaremos |
|---|---|---|
| `UserDetailsService` | Busca um usuário pelo username | `JdbcUserDetailsManager`, que lê as tabelas `users` e `authorities` |
| `PasswordEncoder` | Gera o hash e compara a senha digitada com o hash | `BCryptPasswordEncoder` |
| `AuthenticationProvider` | Junta os dois acima e decide se o login é válido | `DaoAuthenticationProvider` |
| `SecurityContext` | Guarda quem está logado durante a sessão | Lido nos controllers via `Principal` e nos templates via `sec:` |

## O que muda em relação ao roteiro do BitBank

O roteiro do professor foi feito para outro projeto e outra versão. As adaptações:

| Roteiro (BitBank) | dindin | Por quê |
|---|---|---|
| Spring Boot 3.1 / Security 6 | Spring Boot **4.1.1** / Security **7.1** | O projeto já está nessa versão |
| `new DaoAuthenticationProvider()` + `setUserDetailsService(...)` | `new DaoAuthenticationProvider(userDetailsService())` | No Security 7 o construtor vazio e o `setUserDetailsService` **não existem mais** |
| Usuários `admin` e `sagan` criados no bean `UserDetailsService` | Usuários criados no `data.sql` | O dindin já popula o banco pelo `data.sql`, com as senhas BCrypt que você já usa |
| Roles `ADMIN` / `CLIENTE` | `ROLE_ADMINISTRADOR` / `ROLE_CORRENTISTA` | Mantém o enum `Role` que o projeto já tem |
| Correntista escolhe um usuário existente num `<select>` | O cadastro **cria** o usuário junto com o correntista | O dindin não tem tela para cadastrar usuários separadamente |
| Login em `/auth/login`, logout em `/auth/logout` | `/login` e `/logout` | São as URLs que o dindin já usa |
| Telas `operacao`/`transacoes` do BitBank | não se aplica | São telas específicas do BitBank |

---

# Parte 1 — Autenticação (BitBank.09)

## Passo 1 — Adicionando o Spring Security ao projeto

### 📖 Entendendo

São duas dependências:

- **`spring-boot-starter-security`**: o framework em si. Só de estar no projeto, o Spring Boot já **protege todas as URLs** e cria uma tela de login padrão com um usuário temporário (`user`, com uma senha gerada a cada execução). É a configuração "segura por padrão": melhor bloquear tudo e você liberar o que quiser do que o contrário.
- **`thymeleaf-extras-springsecurity6`**: ensina o Thymeleaf a "conversar" com o Security. Ela traz o atributo `sec:authorize` (mostrar um elemento só para quem tem permissão) e o objeto `#authentication` (dados de quem está logado). Usaremos no Passo 10.

O `jbcrypt` sai porque o Spring Security já tem o próprio BCrypt (`BCryptPasswordEncoder`).

> **Por que não tem `<version>`?** O `spring-boot-starter-parent` traz uma lista de versões testadas juntas (o *BOM*). Assim, a versão do Security é sempre compatível com a do Spring Boot.

### 🛠️ Fazendo

1. No `pom.xml`, adicione:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<dependency>
    <groupId>org.thymeleaf.extras</groupId>
    <artifactId>thymeleaf-extras-springsecurity6</artifactId>
</dependency>
```

2. **Remova** a dependência do `jbcrypt` (`org.mindrot`).
3. No VS Code: `Ctrl+Shift+P` → **Java: Reload Projects**.
4. **Pare e inicie** o app de novo. O DevTools recarrega classes, mas **não** carrega dependências novas do `pom.xml`.

### ✅ Teste (opcional, igual ao roteiro)

1. Abra `http://localhost:8080/contas`. Deve aparecer a tela de login **padrão do Spring**, e não a sua.
2. No console, procure a linha `Using generated security password: ...`.
3. Entre com usuário `user` e essa senha.

Repare que você não escreveu nenhuma linha de Java e o app já está protegido.

> Se o projeto não compilar agora (por causa do `PasswordUtil`, que usava o `jbcrypt`), siga direto para o Passo 2. Ele será apagado no Passo 6.

---

## Passo 2 — O modelo de usuários do Spring Security: `User` e `Authority`

### 📖 Entendendo

O Spring Security usa um **esquema padrão de duas tabelas** para guardar usuários no banco. Ele vem do **JAAS** (*Java Authentication and Authorization Service*), o padrão de segurança do Java:

```
users                              authorities
┌──────────────┬──────────┬─────────┐   ┌──────────────┬────────────────────┐
│ username (PK)│ password │ enabled │   │ username (FK)│ authority          │
├──────────────┼──────────┼─────────┤   ├──────────────┼────────────────────┤
│ fred@...     │ $2a$12...│ true    │◄──│ fred@...     │ ROLE_CORRENTISTA   │
│ melqui@...   │ $2a$12...│ true    │◄──│ melqui@...   │ ROLE_ADMINISTRADOR │
└──────────────┴──────────┴─────────┘   └──────────────┴────────────────────┘
```

- **`users`**: o login. Tem o **username**, a **senha criptografada** e o **`enabled`** (se a conta está ativa).
- **`authorities`**: as **permissões** de cada usuário. Um usuário pode ter várias, uma por linha.

Como o banco segue esse formato, o `JdbcUserDetailsManager` (Passo 5) sabe ler os usuários sem você escrever nenhuma consulta SQL.

> **Authority × Role:** *authority* é qualquer permissão (uma String). *Role* é uma authority que, por convenção, começa com `ROLE_`. Quando você escreve `hasRole('ADMINISTRADOR')`, o Spring procura a authority `ROLE_ADMINISTRADOR`. O enum `Role` do dindin já usa esse prefixo, então ele se encaixa direto.

Criamos **entidades JPA** para essas tabelas por dois motivos:
1. O `ddl-auto=update` do Hibernate cria as tabelas sozinho, então você não precisa rodar o `create table` do roteiro na mão.
2. O `Correntista` vai poder se ligar ao `User` com uma associação JPA (Passo 3).

**O mapeamento do `Authority`:**
- A chave primária de `authorities` é **composta**: `username` + `authority`, já que um usuário não pode ter a mesma permissão duas vezes. Chave composta em JPA se faz com uma classe `@Embeddable` (o `AuthorityId`) usada como `@EmbeddedId`.
- As colunas `username` e `authority` aparecem **duas vezes** no mapeamento: dentro do `AuthorityId` e nos campos `username`/`authority`. Para o Hibernate não tentar gravar a mesma coluna duas vezes, os campos de fora têm `insertable = false, updatable = false`. Eles servem **só para leitura**.

### 🛠️ Fazendo

Crie no pacote `model`:

**`model/User.java`**

```java
@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    private String username;
    private String password;
    private Boolean enabled;

    @OneToMany(mappedBy = "username")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Authority> authorities;
}
```

**`model/Authority.java`**

```java
@Entity
@Table(name = "authorities")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Authority {

    @EmbeddedId
    private AuthorityId id;

    @ManyToOne
    @JoinColumn(name = "username", referencedColumnName = "username", insertable = false, updatable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User username;

    @Column(name = "authority", insertable = false, updatable = false)
    private String authority;

    @Embeddable
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthorityId implements Serializable {
        private String username;
        private String authority;
    }
}
```

Crie também o repositório **`repository/UserRepository.java`**. O tipo do ID é `String`, porque a chave de `users` é o username:

```java
public interface UserRepository extends JpaRepository<User, String> {
}
```

> **Diferença do roteiro: `@EqualsAndHashCode.Exclude`.** O `@Data` do Lombok gera `toString()`, `equals()` e `hashCode()` usando **todos** os campos. Numa associação bidirecional (`User` conhece `Authority`, que conhece `User`), o `hashCode()` de um chama o do outro, que chama o do primeiro... até estourar a pilha (`StackOverflowError`). O roteiro só exclui o `toString()`. Aqui excluímos também o `equals`/`hashCode`.

> **Cuidado com o nome `User`.** Existe também a classe `org.springframework.security.core.userdetails.User`. Nas entidades, use o **seu** `br.edu.ifpb.pweb2.dindin.model.User`. Confira os imports que a IDE sugerir.

---

## Passo 3 — Ligando o `Correntista` ao `User`

### 📖 Entendendo

Agora existem dois "mundos":
- **`User`**: o que o Spring Security precisa para **autenticar** (login, senha, ativo, permissões).
- **`Correntista`**: os dados **de negócio** do dindin (nome, contas...).

Separar as duas coisas é uma boa prática: a entidade de negócio não precisa saber de senha. O roteiro faz isso tirando a `senha` do correntista e criando uma associação **um-para-um** com o `User`.

No dindin, além da `senha`, mais dois campos do `Correntista` passam a "morar" no `User`:

| Antes (`Correntista`) | Depois (`User`) |
|---|---|
| `senha` | `users.password` |
| `username` | `users.username` (acessado por `correntista.getUser().getUsername()`) |
| `bloqueado` | `users.enabled` (bloqueado = `enabled false`) |
| `role` | `authorities.authority` (acessado por `correntista.getUser().getAuthorities()`) |

`@JoinColumn(name = "username")` diz que a tabela `correntista` terá uma coluna `username` que é **chave estrangeira** para `users.username`. É o mesmo nome de coluna que já existia, só que agora com significado de FK.

**Por que o `role` também sai do `Correntista`?**
- Quem o Spring Security usa para **autorizar** é a tabela `authorities`. Se o `Correntista` também guardasse um `role`, o mesmo dado ficaria em **dois lugares**.
- Dois lugares podem ficar **diferentes**. Por exemplo: o banco diz `ROLE_ADMINISTRADOR` em `authorities`, mas `ROLE_CORRENTISTA` no `correntista`. Qual vale? Para o Security, só `authorities`, e o painel do admin estaria mostrando um valor falso.
- Com o perfil só em `authorities`, existe **uma única fonte da verdade**.

E o `isAdmin()`? Ele lia o `role` do correntista, então também sai. Para saber o perfil de **quem está logado**, o Security responde: `request.isUserInRole(...)` no controller (Passo 9) e `sec:authorize` no template (Passo 10).

O enum **`Role` continua existindo**, só que não é mais campo de entidade. Ele vira a lista dos perfis válidos, usada no `<select>` do admin e no cadastro (Passo 8). Assim ninguém precisa digitar `"ROLE_ADMINISTRADOR"` à mão em vários lugares.

### 🛠️ Fazendo

Em **`model/Correntista.java`**:

1. **Remova** os campos `username`, `senha`, `bloqueado` e `role`.
2. **Remova** o construtor `Correntista(String nome, String username, String senha, Role role, boolean bloqueado)`. Ele não é usado em lugar nenhum.
3. **Remova** o método `isAdmin()` e o `import` do `Role`.
4. **Adicione** a associação:

```java
@OneToOne
@JoinColumn(name = "username")
private User user;
```

> **O projeto vai parar de compilar neste ponto, e é esperado.** Ainda há código usando o que você removeu: `isAdmin()` no `AuthController`, no `AdminInterceptor` e no `ContaController`; `setRole(...)` no `UsuarioService`. Os Passos 6, 8 e 9 trocam ou apagam cada um deles. Use os erros do compilador como lista do que falta.

Em **`repository/UsuarioRepository.java`**, troque o método de busca:

```java
public Optional<Correntista> findByUserUsername(String username);
```

> **Como o Spring Data entende `findByUserUsername`?** Ele lê o nome do método como um caminho: `findBy` + `User` + `Username` vira "busque o correntista cujo `user.username` seja igual ao parâmetro". O Spring gera a consulta (um `JOIN` com `users`) a partir do nome.

---

## Passo 4 — Banco de dados e `data.sql`

### 📖 Entendendo

**Por que recriar o banco?** O `ddl-auto=update` do Hibernate **adiciona** tabelas e colunas, mas **nunca apaga** colunas, para não perder dados por acidente. As colunas antigas `senha` e `bloqueado` continuariam na tabela `correntista`. Como `bloqueado` é `NOT NULL` (era um `boolean` primitivo), os inserts novos, que não informam essa coluna, falhariam. Em ambiente de desenvolvimento, o caminho mais simples é apagar e deixar o Hibernate recriar tudo.

**A ordem dos inserts importa** por causa das chaves estrangeiras:
1. `users` primeiro, porque é a tabela "mãe";
2. `authorities` depois, porque aponta para `users`;
3. `correntista` por último, porque também aponta para `users`.

**As senhas continuam as mesmas.** O valor `$2a$12$...` é um hash **BCrypt**:
- `$2a$` é a versão do algoritmo;
- `12` é o "custo", ou seja, quantas rodadas de cálculo ele faz (quanto maior, mais lento para um atacante testar senhas);
- o resto é o *salt* + o hash.

O `BCryptPasswordEncoder` entende esse formato, então nenhuma senha precisa mudar.

O usuário **Nabucodonosor**, que estava `bloqueado = true`, vira `enabled = false`.

### 🛠️ Fazendo

1. No seu cliente do PostgreSQL, no banco do dindin, rode o comando abaixo. **Isso apaga todos os dados**, mas o `data.sql` repopula tudo:

```sql
DROP SCHEMA public CASCADE;
CREATE SCHEMA public;
```

2. No **`data.sql`**, troque o bloco `-- 1. CORRENTISTAS` por:

```sql
-- 1. USUÁRIOS (Spring Security)
INSERT INTO users (username, password, enabled) VALUES
('melquisedeque@gmail.com', '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('ludmilla@gmail.com',      '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('fred@gmail.com',          '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('victor@gmail.com',        '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('caue@gmail.com',          '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('rogerio@gmail.com',       '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('mikael@gmail.com',        '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('murilo@gmail.com',        '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('felipe@gmail.com',        '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('nabucodonosor@gmail.com', '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', false)
ON CONFLICT (username) DO NOTHING;

INSERT INTO authorities (username, authority) VALUES
('melquisedeque@gmail.com', 'ROLE_ADMINISTRADOR'),
('ludmilla@gmail.com',      'ROLE_ADMINISTRADOR'),
('fred@gmail.com',          'ROLE_CORRENTISTA'),
('victor@gmail.com',        'ROLE_CORRENTISTA'),
('caue@gmail.com',          'ROLE_CORRENTISTA'),
('rogerio@gmail.com',       'ROLE_CORRENTISTA'),
('mikael@gmail.com',        'ROLE_CORRENTISTA'),
('murilo@gmail.com',        'ROLE_CORRENTISTA'),
('felipe@gmail.com',        'ROLE_CORRENTISTA'),
('nabucodonosor@gmail.com', 'ROLE_CORRENTISTA')
ON CONFLICT DO NOTHING;

-- 2. CORRENTISTAS (sem senha/bloqueado/role; username agora é FK para users)
INSERT INTO correntista (id, nome, username) VALUES
(1, 'Melquisedeque Vital', 'melquisedeque@gmail.com'),
(2, 'Mariana Ludmilla',    'ludmilla@gmail.com'),
(3, 'Fred',                'fred@gmail.com'),
(4, 'Victor',              'victor@gmail.com'),
(5, 'Cauê',                'caue@gmail.com'),
(6, 'Rogério',             'rogerio@gmail.com'),
(7, 'Mikael',              'mikael@gmail.com'),
(8, 'Murilo',              'murilo@gmail.com'),
(9, 'Felipe',              'felipe@gmail.com'),
(10, 'Nabucodonosor',      'nabucodonosor@gmail.com')
ON CONFLICT (id) DO NOTHING;
```

> Repare que o perfil aparece **só** no insert de `authorities`. O `correntista` não diz mais nada sobre ser admin ou não.

3. Renumere os comentários dos blocos seguintes (era `-- 2. NATUREZA`...). É só estética.

> **E o `ON CONFLICT ... DO NOTHING`?** O `data.sql` roda **toda vez** que o app sobe (`spring.sql.init.mode=always`). Sem isso, a segunda execução tentaria inserir os mesmos usuários e daria erro de chave duplicada. É o mesmo problema que o roteiro resolve com o `if` antes de criar os usuários.

---

## Passo 5 — A classe de configuração `SecurityConfig`

### 📖 Entendendo

Esta é a classe mais importante do roteiro: é aqui que você **configura** os filtros que o Spring Security monta. Como no roteiro, ela tem a injeção de um `DataSource` e **4 métodos `@Bean`**.

> **Lembrete: o que é um `@Bean`?** É um método cujo **retorno** o Spring guarda e entrega a quem precisar (injeção de dependência). Ao declarar um `@Bean PasswordEncoder`, por exemplo, qualquer classe que pedir um `PasswordEncoder` com `@Autowired` recebe esse objeto. O Spring Security também procura esses beans para montar a autenticação.

**(a) `DataSource`.** É a conexão com o banco, configurada no `application.properties`. O `JdbcUserDetailsManager` precisa dela para consultar `users` e `authorities`.

**(b) `SecurityFilterChain`.** Configura a cadeia de filtros (Parte 0):

- **`authorizeHttpRequests`:** as **regras de acesso por URL**.
  - `.requestMatchers(...).permitAll()` libera URLs para todo mundo, inclusive quem não está logado.
  - `.anyRequest().authenticated()` exige login em todo o resto. Essa linha substitui o `AuthInterceptor`.
  - As regras são avaliadas **na ordem** e vale a **primeira** que bater com a URL. Por isso o `anyRequest()` sempre vem por último.
  - `/error` precisa estar liberada. Quando acontece um erro, o Spring Boot encaminha para `/error`. Se ela exigisse login, o usuário seria jogado para a tela de login em vez de ver o erro.
- **`formLogin`:** liga o login por formulário (o "método HTTP FORM" do roteiro).
  - `loginPage("/login")` diz que a tela de login é a **sua** (o `GET /login` do `AuthController`), e não a padrão do Spring.
  - O **`POST /login`** é processado **pelo próprio filtro** do Security. Por isso o método de login do `AuthController` deixa de existir.
  - `defaultSuccessUrl("/contas", true)` é para onde o usuário vai depois de logar. O `true` faz ir **sempre** para lá. Com `false`, ele voltaria para a página que tentou abrir antes de ser mandado ao login.
- **`logout`:**
  - `logoutUrl("/logout")` é a URL que dispara o logout. Ela precisa ser **igual** ao `th:action` do botão "Sair".
  - `logoutSuccessUrl("/?logout")` é para onde vai depois de sair. O `?logout` vira um parâmetro que a home usa para mostrar a mensagem.
  - O logout invalida a sessão e limpa o `SecurityContext`: é o que o seu `POST /logout` fazia à mão.

**(c) `UserDetailsService` → `JdbcUserDetailsManager`.**
- O *realm* (o "lugar" de onde vêm os usuários) é o **banco**, nas tabelas do Passo 2.
- Ele é um `UserDetailsService`, que **lê** usuários, e também um `UserDetailsManager`, que **cria, altera e apaga** usuários. Por isso o método devolve `JdbcUserDetailsManager`, e não só `UserDetailsService`: no Passo 8 vamos usá-lo para criar usuários no cadastro.

**(d) `PasswordEncoder` → `BCryptPasswordEncoder`.**
- **Nunca** se guarda senha em texto puro. Guarda-se um **hash**, uma transformação de mão única: dá para calcular o hash a partir da senha, mas não a senha a partir do hash.
- No login, o Security calcula o hash do que foi digitado e compara com o salvo.
- O BCrypt também usa um *salt* aleatório. Por isso, duas pessoas com a mesma senha ficam com hashes diferentes.

**(e) `AuthenticationProvider` → `DaoAuthenticationProvider`.** É quem **executa** a autenticação, juntando (c) e (d):
1. pede o usuário ao `UserDetailsService`;
2. confere se ele está ativo (`enabled`);
3. compara a senha com o `PasswordEncoder`.

> **Diferença do roteiro (Security 7):** no Security 6 se fazia `new DaoAuthenticationProvider()` e depois `setUserDetailsService(...)`. No Security 7 esse construtor vazio e esse setter **foram removidos**. O `UserDetailsService` passa a ser **obrigatório no construtor**. Isso deixa explícito que o provider não funciona sem ele.

> **`@EnableWebSecurity`:** liga a configuração web do Spring Security a partir desta classe. O Spring Boot já faria isso sozinho, mas deixar a anotação explícita documenta a intenção.

### 🛠️ Fazendo

Crie **`config/SecurityConfig.java`**:

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // (a) conexão com o banco
    @Autowired
    private DataSource dataSource;

    // (b) regras de acesso, tela de login e logout
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/cadastro", "/error").permitAll()
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/contas", true)
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/?logout")
                .permitAll());
        return http.build();
    }

    // (c) usuários e permissões vêm das tabelas users/authorities
    @Bean
    public JdbcUserDetailsManager userDetailsService() {
        return new JdbcUserDetailsManager(dataSource);
    }

    // (d) criptografia de senha
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // (e) junta o UserDetailsService com o PasswordEncoder
    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService());
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }
}
```

> **Sintaxe com lambdas.** `auth -> auth.requestMatchers(...)` é o "Lambda DSL" do Spring Security. Cada parte da configuração (`authorizeHttpRequests`, `formLogin`, `logout`) recebe uma função que configura aquele pedaço. Em versões antigas se usava `.and()` para encadear as partes. No Security 7 o `.and()` não existe mais, e só esse estilo funciona.

> **Chamar `userDetailsService()` dentro de `authenticationProvider()` cria dois objetos?** Não. Numa classe `@Configuration`, o Spring intercepta as chamadas a métodos `@Bean` e devolve **o mesmo bean** já criado.

**Opcional: mandar o admin para o painel depois do login, como era antes.** Troque o `.defaultSuccessUrl("/contas", true)` por:

```java
.successHandler((request, response, authentication) -> {
    boolean admin = authentication.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRADOR"));
    response.sendRedirect(admin ? "/admin/correntistas" : "/contas");
})
```

O `successHandler` é um código que roda logo depois de um login bem-sucedido. O objeto `authentication` tem as permissões do usuário que acabou de entrar.

---

## Passo 6 — Removendo a autenticação antiga

### 📖 Entendendo

Tudo o que a autenticação manual fazia agora é responsabilidade do Spring Security:

| Peça antiga | Substituída por |
|---|---|
| `AuthInterceptor` | `.anyRequest().authenticated()` |
| `AdminInterceptor` | `.requestMatchers("/admin/**").hasRole(...)` (Passo 12) |
| `WebConfig` (registrava os interceptors) | não é mais necessária |
| `AuthController` `POST /login` | filtro de login do Security (`formLogin`) |
| `AuthController` `POST /logout` | filtro de logout do Security (`logout`) |
| `AuthService.autenticarUsuario` | `DaoAuthenticationProvider` |
| `AuthService.getUsuarioLogado(session)` | `Principal` (Passo 9) |
| `PasswordUtil` + `jbcrypt` | `BCryptPasswordEncoder` |

Manter código antigo "por garantia" é perigoso: duas peças cuidando da mesma coisa geram comportamentos confusos e difíceis de depurar. Apague tudo.

### 🛠️ Fazendo

1. **Apague** o pacote `interceptor` inteiro (`AuthInterceptor` e `AdminInterceptor`).
2. **Apague** `config/WebConfig.java`.
3. **Apague** `services/AuthService.java`.
4. **Apague** o pacote `util` com o `PasswordUtil`. O roteiro 10 também manda apagar.
5. Em **`AuthController`**:
   - apague o `POST /login` e o `POST /logout`;
   - apague o atributo `authService`;
   - **mantenha** o `GET /login` e os dois métodos de cadastro (eles mudam no Passo 8).
6. Em **`UsuarioService`**, apague o `import java.lang.foreign.Linker.Option;`. Ele não é usado e é ele que quebra a compilação pelo Maven.
7. O **`CorrentistaController`** está vazio, mas importa o `AuthService` e o `HttpSession`. Apague esses imports, ou apague a classe inteira.
8. Procure no projeto por `PasswordUtil`, `AuthService` e `getUsuarioLogado`: não pode sobrar nenhuma referência. O compilador vai apontar as que faltarem, e os Passos 8 e 9 corrigem o resto.

---

## Passo 7 — A tela de login no padrão do Spring Security

### 📖 Entendendo

**Os nomes dos campos.** O filtro de login lê os parâmetros **`username`** e **`password`** do formulário. O seu campo de usuário já se chama `username`, mas o de senha se chama `senha` e precisa mudar.

> Também daria para manter o `senha` e configurar `.passwordParameter("senha")` no `formLogin`. O roteiro segue o padrão, e nós também.

**A mensagem de erro.** Quando o login falha (senha errada, usuário inexistente ou desativado), o Security **redireciona para `/login?error`**. Não há mais flash attribute, porque não é o seu controller que trata o login. No Thymeleaf, `${param.error}` lê esse parâmetro da URL e é verdadeiro quando ele existe.

**A mensagem de logout.** Funciona igual: o `logoutSuccessUrl("/?logout")` manda para a home com `?logout` na URL, e a home mostra a mensagem com `${param.logout}`.

**CSRF: por que os formulários continuam funcionando.**
- CSRF (*Cross-Site Request Forgery*) é um ataque em que um site malicioso faz o **seu navegador**, que está logado no dindin, enviar um formulário para o dindin sem você saber. Por exemplo, um POST para apagar uma conta.
- O Spring Security bloqueia isso exigindo, em todo POST, um **token secreto** que só as páginas do próprio dindin conhecem.
- Você não precisa fazer nada: quando o Spring Security está no projeto, **todo `<form>` com `th:action` recebe esse token automaticamente**, num campo escondido (`<input type="hidden" name="_csrf">`). Todos os formulários do dindin já usam `th:action`.
- Um `<form action="...">` sem `th:` ficaria **sem token** e daria erro 403.

### 🛠️ Fazendo

1. Em **`templates/auth/form.html`**, troque o rótulo e o campo da senha:

```html
<label for="password" class="block text-sm font-medium text-gray-700 mb-1">Senha</label>
<input type="password" id="password" name="password" required
    class="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-brand-purple focus:outline-none"
    placeholder="••••••••">
```

2. Ainda no `auth/form.html`, troque a `<div>` da `mensagemCredenciaisInvalidas` por:

```html
<div th:if="${param.error}" class="w-full text-center bg-red-100 text-red-700 p-2 rounded mb-4 text-sm">
    Login e/ou senha inválidos!
</div>
```

3. Em **`templates/home.html`**, troque a `<div>` da `mensagemLogout` por:

```html
<div th:if="${param.logout}"
    class="mb-6 p-4 bg-green-100 border border-green-400 text-green-700 rounded-lg max-w-md w-full">
    <span>Você deslogou com sucesso</span>
</div>
```

### ✅ Teste

Abra a tela de login, clique com o botão direito → **Exibir código-fonte** e procure por `_csrf`. Deve haver um `<input type="hidden">` dentro do formulário, que você não escreveu. É o token CSRF.

---

## Passo 8 — Cadastro criando o `User` junto com o `Correntista`

### 📖 Entendendo

Agora, para alguém conseguir logar, **três coisas** precisam existir no banco:
1. a linha em `users`, com username, senha criptografada e `enabled`;
2. a linha em `authorities`, com o perfil;
3. o `Correntista`, ligado ao `User`.

O roteiro cria os usuários com `JdbcUserDetailsManager.createUser(...)`, e usaremos o mesmo método. Ele recebe um `UserDetails`, montado com o *builder* `User.withUsername(...)` do **Spring Security**, e grava `users` e `authorities` de uma vez.

**Por que `@Transactional`?** O cadastro faz várias gravações: `users`, `authorities` e `correntista`. Se a última falhar, as outras precisam ser **desfeitas**, senão sobraria um usuário sem correntista. Com `@Transactional`, ou tudo é gravado, ou nada.

**Por que `username`, `password` e `role` viram parâmetros separados?** O `Correntista` não tem mais esses campos, então o `th:field="*{username}"` (que liga o campo à propriedade do objeto) não funciona mais. Os campos passam a ter só `name="..."` e chegam ao controller como parâmetros comuns do método. O mesmo vale para o perfil: ele vira um **parâmetro do `cadastrar`**, e quem chama decide qual é.

> **Como uma String do formulário vira `Role`?** O `<select>` envia o texto `ROLE_ADMINISTRADOR`. Se o parâmetro do método for do tipo `Role`, o Spring converte sozinho, procurando a constante do enum com esse nome. Um valor que não existe no enum dá erro 400 (*Bad Request*), e não chega ao seu código.

**Segurança: *mass assignment*.**
- Quando o controller recebe `Correntista usuario`, o Spring preenche o objeto com **todos** os campos que vierem na requisição, inclusive os que **não estão** no formulário.
- Se o `Correntista` tivesse um campo `role`, alguém mal-intencionado poderia adicionar `role=ROLE_ADMINISTRADOR` à requisição de cadastro e virar admin.
- Como o `role` saiu do `Correntista` (Passo 3), **não há mais campo para ser preenchido**. No cadastro **público**, o perfil é escrito no próprio código (`Role.ROLE_CORRENTISTA`), e nada que venha na requisição muda isso.
- No cadastro do **admin**, o perfil vem do `<select>` de propósito. Ali não há risco, porque só um admin chega a essa URL (Parte 2).

### 🛠️ Fazendo

1. Em **`UsuarioService`**, injete as dependências:

```java
@Autowired
private UserRepository userRepository;

@Autowired
private JdbcUserDetailsManager userDetailsManager;

@Autowired
private PasswordEncoder passwordEncoder;
```

2. Troque os métodos `findByUsername`, `usuarioJaExiste` e `cadastrar`:

```java
public Correntista findByUsername(String username) {
    return usuarioRepository.findByUserUsername(username).get();
}

public boolean usuarioJaExiste(String username) {
    return userDetailsManager.userExists(username);
}

@Transactional
public void cadastrar(Correntista correntista, String username, String senha, Role role) {
    // grava em users + authorities, com a senha criptografada
    userDetailsManager.createUser(
        org.springframework.security.core.userdetails.User.withUsername(username)
            .password(passwordEncoder.encode(senha))
            .authorities(role.name())
            .build());

    // liga o correntista ao User recém-criado e salva
    correntista.setUser(userRepository.findById(username).get());
    usuarioRepository.save(correntista);
}
```

> **`role.name()`** devolve o nome da constante do enum como String: `Role.ROLE_CORRENTISTA.name()` é `"ROLE_CORRENTISTA"`. É exatamente o texto que vai para a coluna `authorities.authority`.

> O `User.withUsername(...)` aparece com o nome completo (`org.springframework.security.core.userdetails.User`) porque o seu `model.User` já está importado na classe. Duas classes com o mesmo nome não podem ser importadas juntas.

> Use o `@Transactional` do pacote `org.springframework.transaction.annotation`.

3. Em **`AuthController`**, o cadastro público:

```java
@PostMapping("/cadastro")
public String cadastrar(Correntista usuario, String username, String password,
                        RedirectAttributes redirectAttributes) {
    if (usuarioService.usuarioJaExiste(username)) {
        redirectAttributes.addFlashAttribute("mensagemErro", "Esse email já está em uso.");
        return "redirect:/cadastro";
    }

    // o perfil é fixo no código: ninguém vira admin pelo cadastro público
    usuarioService.cadastrar(usuario, username, password, Role.ROLE_CORRENTISTA);
    redirectAttributes.addFlashAttribute("mensagemSucesso", "Cadastro realizado com sucesso!");
    return "redirect:/login";
}
```

4. Em **`AdminController`**, o cadastro feito pelo admin. Aqui o perfil chega como parâmetro `Role role`, vindo do `<select>`:

```java
@PostMapping("/correntistas")
public String adicionarCorrentista(Correntista usuario, String username, String password,
                                   Role role, RedirectAttributes attr) {
    if (usuarioService.usuarioJaExiste(username)) {
        attr.addFlashAttribute("mensagemUsernameInvalido", "Esse username já existe, pense em outro");
        return "redirect:/admin/correntistas/novo";
    }

    usuarioService.cadastrar(usuario, username, password, role);
    return "redirect:/admin/correntistas";
}
```

> **Não apague** a linha `model.addAttribute("roles", List.of(Role.values()));` do `formNovoCorrentista`. É ela que entrega ao template a lista de perfis para montar as opções do `<select>`.

> **Isso corrige um bug antigo.** Antes, o admin salvava o correntista com `usuarioService.save(usuario)`, ou seja, com a senha **sem criptografia**. Esse usuário nunca conseguia logar, porque o login comparava a senha digitada com um "hash" que era texto puro.

5. Nos templates, os campos de login e senha trocam `th:field` por `name`:
   - **`auth/cadastro.html`:** `th:field="*{username}"` → `name="username"` e `th:field="*{senha}"` → `name="password"`;
   - **`admin/correntistas/form.html`:** a mesma troca nos campos de e-mail e senha, e também no `<select>` do perfil: `th:field="*{role}"` → `name="role"`. O `role` não é mais propriedade do `Correntista`, então o `*{role}` não teria a que se ligar. As opções continuam vindo de `th:each="r : ${roles}"`.

6. Em **`admin/correntistas/lista.html`**, duas colunas mudam. Como no passo 7c do roteiro, confira se o correntista tem usuário antes de ler os dados dele.

   - O **login**:

```html
<td class="p-3" th:text="${cor.user != null ? cor.user.username : '-'}">email@email.com</td>
```

   - O **perfil**, que antes era `${cor.role}`, agora vem das authorities do usuário:

```html
<td class="p-3" th:text="${cor.user != null ? #strings.listJoin(cor.user.authorities.![authority], ', ') : '-'}">ROLE_CORRENTISTA</td>
```

> **Lendo a expressão do perfil por partes:**
> - `cor.user.authorities` é a lista de `Authority` do usuário (o `@OneToMany` do Passo 2).
> - `.![authority]` é uma **projeção** do SpEL: "dessa lista, pegue só o campo `authority` de cada item". O resultado é uma lista de Strings, como `["ROLE_ADMINISTRADOR"]`.
> - `#strings.listJoin(lista, ', ')` junta a lista num texto só, separado por vírgula. Hoje cada usuário tem um perfil só, mas a tabela `authorities` permite vários.
>
> Isso **só funciona** se o `@OneToMany` do `User` tiver o `mappedBy = "username"`. Sem ele, o Hibernate procura uma tabela de ligação que não existe e dá erro.

> **Ponto de atenção: o "N+1".**
> - A lista `authorities` é carregada **sob demanda** (*lazy*): o Hibernate só busca as authorities quando o template pede.
> - Na tabela do admin, isso gera **uma consulta a mais para cada correntista**: 1 consulta para a lista + N para as authorities. É o famoso problema "N+1".
> - Para uma lista pequena como a do admin, não pesa.
> - Funciona dentro do template porque o Spring Boot mantém a conexão com o banco aberta até a página terminar de renderizar (`spring.jpa.open-in-view`, ligado por padrão). É por isso que aparece um aviso sobre `open-in-view` no console quando o app sobe.

> **Quer mostrar "ADMINISTRADOR" em vez de "ROLE_ADMINISTRADOR"?** Troque `cor.user.authorities.![authority]` por `cor.user.authorities.![authority.replace('ROLE_', '')]`.

---

## Passo 9 — Descobrindo quem está logado nos controllers: `Principal`

### 📖 Entendendo

Antes, o controller pegava o usuário da sessão: `authService.getUsuarioLogado(session)`. Agora quem sabe quem está logado é o Spring Security, que guarda essa informação no **`SecurityContext`**.

O roteiro usa a interface **`java.security.Principal`**:
- Basta declarar um parâmetro `Principal principal` no método do controller, e o Spring **injeta** o usuário logado.
- `principal.getName()` devolve o **username**. No dindin, é o e-mail.
- Com o username, buscamos o `Correntista` no banco com o `findByUsername` do Passo 8.

Nas palavras do roteiro: esse objeto é mantido no servidor depois da autenticação e fica lá durante a sessão de trabalho, ou seja, enquanto o usuário não fizer logout.

**E para saber se é admin?** O `HttpServletRequest` tem o método `isUserInRole("ADMINISTRADOR")`. Com o Spring Security, ele consulta as authorities do usuário logado (e acrescenta o `ROLE_` sozinho). Ele substitui o `usuarioLogado.isAdmin()`.

### 🛠️ Fazendo

Em **`ContaController`**, troque o `AuthService` por `UsuarioService`:

```java
@Autowired
private UsuarioService usuarioService;
```

**`listaContas`:**

```java
@GetMapping
public String listaContas(Principal principal, Model model) {
    Correntista correntista = usuarioService.findByUsername(principal.getName());
    model.addAttribute("contas", contaService.findByCorrentista(correntista));
    return "contas/lista";
}
```

**`addConta`:** faça a mesma troca. O parâmetro `HttpSession session` vira `Principal principal`, e o `authService.getUsuarioLogado(session)` vira `usuarioService.findByUsername(principal.getName())`.

**`deletarConta`:**

```java
@PostMapping("/{id}/deletar")
public String deletarConta(@PathVariable("id") Long idConta, HttpServletRequest request) {
    Optional<Conta> optConta = contaService.findById(idConta);

    if (optConta.isPresent()) {
        Long ownerId = optConta.get().getCorrentista().getId();
        contaService.deleteById(idConta);
        if (request.isUserInRole("ADMINISTRADOR")) {
            return "redirect:/admin/correntista/" + ownerId + "/contas";
        }
    }
    return "redirect:/contas";
}
```

Por fim, apague os imports que ficaram sem uso (`HttpSession`, `AuthService`).

> O `Principal` é do pacote **`java.security`**, e não do Spring. É uma interface padrão do Java que o Spring Security implementa.

---

## Passo 10 — Templates: `sec:authorize` e `#authentication`

### 📖 Entendendo

O `session.usuarioLogado` não existe mais, porque o Security não guarda o seu `Correntista` na sessão. Nos templates, usamos o que o **`thymeleaf-extras-springsecurity6`** oferece:

| Recurso | Para que serve | Exemplo |
|---|---|---|
| `sec:authorize="expressão"` | Só gera o elemento se a expressão for verdadeira | `sec:authorize="hasRole('ADMINISTRADOR')"` |
| `sec:authentication="propriedade"` | Escreve uma informação do usuário logado | `sec:authentication="name"` |
| `${#authentication}` | O objeto de autenticação, para usar em expressões `th:` | `${#authentication.name}` |

Expressões úteis no `sec:authorize`:
- `isAuthenticated()`: está logado?
- `isAnonymous()`: não está logado?
- `hasRole('X')`: tem a role `ROLE_X`?
- `hasAnyRole('X','Y')`: tem pelo menos uma das roles?

Neste projeto o nome vai para o fragment `menuUsuario` como **parâmetro**. Por isso usamos `${#authentication.name}` dentro do `th:replace`, em vez do `sec:authentication="name"` do roteiro. As duas formas dão o mesmo resultado: o **username** (o e-mail).

> **Importante:** o `sec:authorize` só **esconde** o elemento no HTML. Ele **não protege** a URL: quem souber o endereço ainda consegue acessar. A proteção de verdade vem da Parte 2, na `SecurityConfig`. O roteiro 10 começa justamente mostrando isso.

> **O `xmlns:sec`** declara o "apelido" `sec` para o dialeto do Spring Security, assim como o `xmlns:th` faz para o Thymeleaf. Ele não é obrigatório para funcionar, mas ajuda a IDE e documenta de onde vem o atributo.

### 🛠️ Fazendo

1. Em **`fragments/header.html`**, adicione o namespace na tag `<html>`:

```html
<html lang="pt-BR" xmlns:th="http://www.thymeleaf.org"
      xmlns:sec="http://www.thymeleaf.org/extras/spring-security">
```

2. No fragment **`cabecalho`**:
   - no `th:with`, apague `usuario=${session.usuarioLogado},` e mantenha os outros dois;
   - no link "Painel Admin", troque `th:if="${usuario?.isAdmin()}"` por:

```html
sec:authorize="hasRole('ADMINISTRADOR')"
```

   - no menu do usuário, troque `${usuario?.nome ?: 'Usuário'}` por `${#authentication.name}`:

```html
<div th:replace="~{fragments/header :: menuUsuario(${#authentication.name}, ${mostrarMenuSair})}"></div>
```

3. No fragment **`cabecalhoAdmin`**: apague `usuario=${session.usuarioLogado},` do `th:with` e troque `${usuario?.nome ?: 'Admin'}` por `${#authentication.name}`.

4. Em **`contas/extrato.html`**, os dois links "Voltar" comparavam o id da sessão com o dono da conta. Agora comparam o **username** de quem está logado com o username do dono:

```html
<a th:if="${conta.correntista != null and #authentication.name == conta.correntista.user.username}" ...>
<a th:if="${conta.correntista != null and #authentication.name != conta.correntista.user.username}" ...>
```

5. Em **`admin/categorias/lista.html`**, o header ainda está escrito na própria página e usa `session.usuarioLogado`. Converta a página para o layout de admin, como as outras:

```html
<html xmlns:th="http://www.thymeleaf.org" xmlns:layout="http://www.ultraq.net.nz/thymeleaf/layout"
    layout:decorate="~{layouts/admin(titulo='Admin Categorias')}">
<body>
    <main layout:fragment="conteudo" class="...">
        ...conteúdo da página...
    </main>
</body>
</html>
```

6. Procure no projeto por `session.usuarioLogado`: não pode sobrar nenhum.

---

## ✅ Teste da Parte 1

1. Recarregue o projeto (**Java: Reload Projects**) e **reinicie** o app.
2. Abra `http://localhost:8080/contas` **sem estar logado**. Deve **ir para o login**. Repare que não existe mais interceptor: quem faz isso é o Security.
3. Entre com `fred@gmail.com` e a senha de sempre. Deve abrir **Minhas Contas**, com o e-mail no menu.
4. Clique em **Sair**. Deve voltar para a home com "Você deslogou com sucesso".
5. Tente logar com uma **senha errada**. Deve aparecer "Login e/ou senha inválidos!", e a URL deve terminar em `?error`.
6. Tente `nabucodonosor@gmail.com` (`enabled = false`). **Não** deve entrar.
7. Cadastre um usuário novo pela tela de cadastro e faça login com ele.
8. Logado como admin (`melquisedeque@gmail.com`), crie um correntista no painel e faça login com ele.

> **Ainda falta algo.** Faça login como `fred@gmail.com` e digite `http://localhost:8080/admin/correntistas` na barra de endereço. **Abriu!** O link "Painel Admin" está escondido, mas a URL não está protegida. A Parte 2 corrige isso, assim como o roteiro mostra no começo da prática de autorização.

---

# Parte 2 — Autorização (BitBank.10/11)

## Passo 11 — Restringindo menus pelo papel do usuário

### 📖 Entendendo

O primeiro nível de autorização é **de interface**: não mostrar ao usuário opções que ele não pode usar. Isso melhora a experiência, mas **não é segurança**. É o que o roteiro faz primeiro com os menus "Correntistas" e "Contas".

No dindin, o link "Painel Admin" do header já usa `sec:authorize="hasRole('ADMINISTRADOR')"` desde o Passo 10.

### ✅ Teste

- Logado como `fred@gmail.com`: o link "Painel Admin" **não** aparece.
- Logado como `melquisedeque@gmail.com`: ele aparece.

---

## Passo 12 — Restringindo o acesso na classe de configuração

### 📖 Entendendo

Como o teste da Parte 1 mostrou, esconder o link não basta. O roteiro chama isso de "séria violação de autorizações": não adianta esconder os menus se o sistema não verifica as autorizações de uso desses recursos.

A proteção de verdade fica no **servidor**: na `SecurityConfig`, cada grupo de URLs ganha a regra de quem pode acessar.

- `hasRole("ADMINISTRADOR")`: só quem tem a authority `ROLE_ADMINISTRADOR`.
- `hasAnyRole("ADMINISTRADOR", "CORRENTISTA")`: quem tiver qualquer uma das duas.
- `/admin/**`: o `**` significa "qualquer coisa depois", em qualquer nível. Pega `/admin/correntistas`, `/admin/correntista/3/contas`, `/admin/categorias`...

**A ordem continua importando.** As regras são lidas de cima para baixo, e vale a primeira que bater. Por isso:
- as regras mais **específicas** vêm primeiro;
- o `anyRequest()` vem sempre por **último**.

Se `anyRequest().authenticated()` viesse antes de `/admin/**`, um correntista logado bateria nele primeiro e entraria no admin.

Quando um usuário **logado** tenta acessar algo que o perfil dele não permite, o Security responde **403 Forbidden**. Se ele **não** estiver logado, é mandado para o login.

### 🛠️ Fazendo

No `securityFilterChain` da `SecurityConfig`, acrescente as regras **antes** do `anyRequest()`:

```java
.authorizeHttpRequests(auth -> auth
    .requestMatchers("/", "/login", "/cadastro", "/error").permitAll()
    .requestMatchers("/admin/**").hasRole("ADMINISTRADOR")
    .requestMatchers("/contas/**", "/transacoes/**", "/comentarios/**")
        .hasAnyRole("ADMINISTRADOR", "CORRENTISTA")
    .anyRequest().authenticated())
```

### ✅ Teste

- Logado como `fred@gmail.com`, abra `http://localhost:8080/admin/correntistas`. Deve dar **403 (Forbidden)**.
- Logado como admin, deve abrir normalmente.

---

## Passo 13 — Personalizando a página de "Acesso negado"

### 📖 Entendendo

A página padrão do 403 é feia e técnica. O Security permite trocar por uma página sua com `exceptionHandling(...).accessDeniedPage("/acesso-negado")`. Quando o acesso for negado, ele **encaminha** a requisição para essa URL, que é atendida por um controller comum como qualquer outra.

Usamos o layout `publico`, criado na aula de layouts, porque a página não precisa do header.

### 🛠️ Fazendo

1. Crie **`templates/auth/acesso-negado.html`**. É a sugestão do roteiro, com o layout do dindin:

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org" xmlns:layout="http://www.ultraq.net.nz/thymeleaf/layout"
    layout:decorate="~{layouts/publico(titulo='Acesso Negado')}">
<body>
    <main layout:fragment="conteudo" class="max-w-md w-full bg-white p-8 rounded-xl shadow-md border border-gray-100 text-center">
        <span class="material-symbols-outlined text-5xl text-red-500">block</span>
        <h1 class="text-2xl font-bold mb-2">Oops!</h1>
        <p class="text-gray-600 mb-6">Os seus perfis não permitem o acesso a este recurso! Contacte o administrador.</p>
        <a th:href="@{/contas}" class="text-brand-purple font-bold underline">Voltar para Minhas Contas</a>
    </main>
</body>
</html>
```

2. No **`AuthController`**, crie a rota:

```java
@GetMapping("/acesso-negado")
public String acessoNegado() {
    return "auth/acesso-negado";
}
```

3. Na **`SecurityConfig`**, logo depois do `.logout(...)`, acrescente:

```java
.exceptionHandling(ex -> ex.accessDeniedPage("/acesso-negado"))
```

### ✅ Teste

Repita o acesso de `fred@gmail.com` a `/admin/correntistas`. Agora deve aparecer a **sua** página.

---

## Passo 14 — Autorização por anotação (`@PreAuthorize`)

### 📖 Entendendo

Até aqui a autorização foi **por URL**, na `SecurityConfig`. O Spring Security também permite autorizar **por método**, com anotações no próprio controller (ou service):

```java
@PreAuthorize("hasRole('ADMINISTRADOR')")
```

- **`@PreAuthorize`:** confere a expressão **antes** de executar o método. Se for falsa, nega o acesso (403).
- **Na classe:** vale para **todos os métodos** dela.
- **No método:** vale só para aquele método, e tem prioridade sobre a anotação da classe.
- **`@EnableMethodSecurity`:** liga esse recurso. Sem ela, as anotações são simplesmente ignoradas.

| | Por URL (`SecurityConfig`) | Por método (`@PreAuthorize`) |
|---|---|---|
| Onde fica a regra | Num lugar só | Junto do código que ela protege |
| Bom para | Regras gerais por área (`/admin/**`) | Regras específicas de um método |
| Protege chamadas internas (service)? | Não, só requisições HTTP | Sim, se a anotação estiver no service |

Como o roteiro diz, você pode **combinar** as duas formas.

### 🛠️ Fazendo

1. Na `SecurityConfig`, **comente** a regra do `/admin/**`, para ver a anotação funcionando sozinha:

```java
// .requestMatchers("/admin/**").hasRole("ADMINISTRADOR")
```

2. Ainda na `SecurityConfig`, habilite a autorização por método:

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
```

3. No **`AdminController`**, anote a **classe**:

```java
@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class AdminController {
```

4. Opcional, igual ao roteiro: no **`ContaController`**, anote a classe com:

```java
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'CORRENTISTA')")
```

### ✅ Teste

Refaça o login como admin e como correntista: as restrições devem continuar funcionando, agora pela anotação.

Depois, decida se quer **descomentar** a regra do `/admin/**`. Manter as duas formas é uma defesa a mais.

---

## Checklist final

- [ ] `pom.xml`: `spring-boot-starter-security` e `thymeleaf-extras-springsecurity6` adicionados, `jbcrypt` removido
- [ ] `model/User`, `model/Authority`, `repository/UserRepository` criados
- [ ] `Correntista` sem `username`/`senha`/`bloqueado`/`role` e sem `isAdmin()`, com `@OneToOne User user`
- [ ] Banco recriado e `data.sql` com `users` → `authorities` → `correntista` (perfil só em `authorities`)
- [ ] `UsuarioService.cadastrar(..., Role role)`; select do admin com `name="role"`; lista do admin mostrando as authorities
- [ ] `config/SecurityConfig` com `DataSource` e os 4 beans, mais as regras por perfil, a página de 403 e o `@EnableMethodSecurity`
- [ ] Apagados: `interceptor/`, `WebConfig`, `AuthService`, `util/PasswordUtil`, `POST /login` e `POST /logout`
- [ ] Login com `name="password"` e `${param.error}`; home com `${param.logout}`
- [ ] Cadastro público e do admin criando o `User` com senha criptografada
- [ ] Controllers usando `Principal`; nenhum `session.usuarioLogado` sobrando
- [ ] Página `auth/acesso-negado` funcionando

---

## Glossário

| Termo | Significado |
|---|---|
| **Autenticação** | Confirmar quem o usuário é (login e senha) |
| **Autorização** | Decidir o que o usuário pode fazer (perfis) |
| **Authority** | Uma permissão do usuário, guardada como String |
| **Role** | Uma authority com o prefixo `ROLE_`; `hasRole('X')` procura `ROLE_X` |
| **Principal** | O usuário autenticado; `getName()` devolve o username |
| **SecurityContext** | Onde o Spring Security guarda quem está logado durante a sessão |
| **Security Filter Chain** | A cadeia de filtros que toda requisição atravessa antes do controller |
| **UserDetailsService** | Componente que busca um usuário pelo username |
| **PasswordEncoder** | Componente que gera e confere hashes de senha |
| **AuthenticationProvider** | Componente que executa a autenticação (busca o usuário e confere a senha) |
| **BCrypt** | Algoritmo de hash de senha, com *salt* e custo configurável |
| **Hash** | Transformação de mão única: da senha se chega ao hash, mas não o contrário |
| **Salt** | Valor aleatório misturado à senha antes do hash, para que senhas iguais gerem hashes diferentes |
| **CSRF** | Ataque em que outro site faz o seu navegador enviar formulários em seu nome; bloqueado por um token |
| **403 Forbidden** | O usuário está logado, mas não tem permissão para aquele recurso |
| **JAAS** | Padrão Java de autenticação e autorização, de onde vem o esquema `users`/`authorities` |
| **Mass assignment** | Quando a requisição preenche campos do objeto que o formulário não deveria permitir |

---

## Ficou de fora (pode ser o próximo passo)

- **Dono do recurso:** um correntista ainda consegue abrir `/contas/5` mesmo que a conta 5 seja de outra pessoa. As regras deste roteiro protegem por **perfil** (é correntista?), não por **dono** (a conta é dele?). Dá para resolver com uma checagem no `ContaService`, comparando `conta.getCorrentista().getUser().getUsername()` com `principal.getName()`, ou com um `@PreAuthorize` que chama um método de verificação.
- **Mostrar o nome em vez do e-mail no header:** dá para fazer com um `@ControllerAdvice` que busca o correntista pelo `Principal` e coloca o nome no `Model` de todas as páginas.
