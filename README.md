# Kardex

Sistema de gerenciamento de estoque: cadastro de produtos com SKU, entrada por **lotes com validade**, saída automática pelo **FEFO/FIFO**, **histórico imutável** de movimentações, **alertas diários** de estoque baixo e de vencimento, **perfis de acesso** (Admin e Operador) e **relatórios** de giro e balanço em JSON, CSV e PDF.

Projeto feito para praticar **regras de negócio no domínio**, **Spring Security**, **tarefas agendadas** e **consultas de relatório com SQL**, com uma API em Spring Boot, MySQL rodando no Docker e um front em Angular.

## Funcionalidades

- **Produtos e categorias**: SKU único, preço de custo e de venda, unidade de medida (un, cx, pct, kg, L, m), estoque mínimo e se é perecível. Produto com histórico não é apagado: é inativado.
- **Lotes e validade (FEFO/FIFO)**: cada entrada cria um lote com código, validade e custo. Na saída, o sistema escolhe os lotes sozinho: **o que vence primeiro sai primeiro**; sem validade, **o que entrou primeiro sai primeiro**. Lote vencido não sai em venda: sai como perda.
- **Histórico de movimentações (auditoria)**: toda entrada, saída, perda e ajuste vira uma linha com data, hora, quantidade, motivo, usuário e o saldo depois da operação. A tabela é imutável: nem a API nem alguém conectado direto no MySQL consegue alterar ou apagar uma linha.
- **Alertas automatizados**: uma rotina com `@Scheduled` roda todo dia às 7h e avisa (no log e por e-mail) o que está abaixo do mínimo, o que vence nos próximos 15 dias e o que já venceu e ainda tem saldo.
- **Controle de acesso (RBAC)**: o Admin cadastra, ajusta o estoque, registra perdas e vê os relatórios; o Operador consulta e registra entradas e saídas.
- **Relatórios**: giro de estoque e balanço financeiro, por período, em JSON, CSV (pronto para o Excel) e PDF.
- **Front**: painel com os números do estoque e o movimento dos últimos 30 dias, catálogo, ficha do produto com os lotes **na ordem em que vão sair**, formulário de saída que **mostra antes quais lotes serão usados**, histórico com filtros, alertas, relatórios com gráficos e download, categorias e usuários. Tema claro e escuro, e o menu muda conforme o perfil.

## Telas

O visual segue dashboards de referência: menu lateral escuro, destaque verde-limão, cards arredondados e pílulas de status.

| Tela | O que tem |
|---|---|
| **Login** | Usuários de exemplo com um clique (admin e operador). |
| **Painel** | Valor em estoque, produtos ativos, abaixo do mínimo e validades; gráfico de colunas de saídas, entradas ou perdas por dia (em R$); próximos a vencer; últimas movimentações; estoque baixo com anel de progresso. |
| **Produtos** | Busca por nome ou SKU, filtro por categoria, "abaixo do mínimo" e inativos; barra de estoque em relação ao mínimo; cadastro (admin). |
| **Produto** | Estoque atual, disponível para saída, vencido e valor; **lotes numerados na ordem de saída** (o vencido aparece marcado e fora da contagem); perda e ajuste por lote (admin); histórico do produto. |
| **Movimentações** | Histórico paginado com filtros por período, tipo, produto e usuário; nova entrada e nova saída. |
| **Alertas** | Abaixo do mínimo, vencendo e vencidos, com o valor em risco; o admin roda a rotina na hora. |
| **Relatórios** (admin) | Giro: ranking de quem mais gira e a tabela completa. Balanço: gráfico em cascata (inicial + entradas − saídas − perdas ± ajustes = final). Download em CSV e PDF. |
| **Categorias** e **Usuários** (admin) | Cadastro, edição, exclusão de categoria vazia, inativação de usuário. |

### Prints

![Painel com valor em estoque, produtos ativos, abaixo do mínimo, validades, gráfico de saídas dos últimos 30 dias e lotes perto de vencer](docs/prints/painel.png)

| Login | Produtos |
|---|---|
| ![Tela de login com os usuários de exemplo admin e operador](docs/prints/login.png) | ![Catálogo de produtos com busca, filtros e barra de estoque em relação ao mínimo](docs/prints/produtos.png) |

| Produto | Movimentações |
|---|---|
| ![Ficha do Leite integral com estoque, valor e os lotes na ordem de saída, o vencido marcado](docs/prints/produto.png) | ![Histórico de movimentações com filtros por período, tipo, produto e usuário](docs/prints/movimentacoes.png) |

| Alertas | Relatórios |
|---|---|
| ![Alertas de estoque abaixo do mínimo, vencendo em 15 dias e vencidos com saldo](docs/prints/alertas.png) | ![Relatório de giro de estoque com o ranking de quem mais gira](docs/prints/relatorios.png) |

## Tecnologias

| Camada | Tecnologias |
|---|---|
| API | Java 17, Spring Boot 4 (Web MVC, Data JPA, Validation, Security, Mail), Lombok |
| Banco | MySQL 8.4 (Docker), Flyway para versionar o schema, H2 nos testes |
| Relatórios | OpenPDF (PDF) e CSV gerado à mão |
| Front | Angular 22 (componentes standalone, signals), gráficos feitos à mão em HTML/CSS e SVG (sem biblioteca), temas claro e escuro, fonte Plus Jakarta Sans |
| E-mail | Mailpit (Docker): servidor de e-mail de teste, com caixa de entrada no navegador |
| Qualidade | JUnit 5 + AssertJ (domínio), Mockito (services), `@WebMvcTest` + Spring Security Test (web), MockMvc + H2 (integração), collection do Postman, GitHub Actions |

## Modelo de domínio

```mermaid
classDiagram
    direction LR
    class Produto {
        -String sku
        -UnidadeMedida unidadeMedida
        -BigDecimal estoqueAtual
        -BigDecimal estoqueMinimo
        -boolean perecivel
        +darEntrada() Entrada
        +darSaida(lotes) List~Movimentacao~
        +registrarPerda(lote) Movimentacao
        +ajustarLote(lote, contagem) Movimentacao
        +isAbaixoDoMinimo() boolean
        +inativar()
    }
    class Lote {
        -String codigo
        -LocalDate validade
        -BigDecimal saldo
        -BigDecimal custoUnitario
        +ORDEM_DE_SAIDA$ Comparator
        +isVencido(hoje) boolean
        +situacao(hoje) SituacaoValidade
    }
    class Movimentacao {
        <<imutável>>
        TipoMovimentacao tipo
        BigDecimal quantidade
        BigDecimal saldoLoteApos
        BigDecimal estoqueProdutoApos
        String motivo
        String usuario
        LocalDateTime dataHora
    }
    class TipoMovimentacao {
        <<enum>>
        ENTRADA, SAIDA, PERDA
        AJUSTE_POSITIVO, AJUSTE_NEGATIVO
        +comSinal(quantidade)
    }
    class UnidadeMedida {
        <<enum>>
        UN, CX, PCT, KG, L, M
        +validar(quantidade)
    }
    class Usuario {
        String login
        String senha (BCrypt)
        Perfil perfil
    }
    Categoria "1" --> "*" Produto
    Produto "1" --> "*" Lote
    Lote "1" --> "*" Movimentacao
    Movimentacao --> TipoMovimentacao
    Produto --> UnidadeMedida
    Usuario --> Perfil
```

As regras ficam **dentro das entidades**. Os services só travam o produto, buscam os lotes, chamam o domínio e gravam o que ele devolveu. O estoque só muda pelos quatro métodos de movimentação de `Produto`, e todos devolvem as `Movimentacao` geradas: é impossível mexer no estoque sem deixar rastro no histórico.

## Como funciona a saída (FEFO/FIFO)

Toda a regra está em `Lote.ORDEM_DE_SAIDA`:

1. **FEFO** (*First Expired, First Out*): o lote com a validade mais próxima sai primeiro;
2. **FIFO** (*First In, First Out*): sem validade, ou com a mesma validade, sai primeiro o que entrou primeiro;
3. lotes **vencidos são pulados**: venda não leva mercadoria vencida. Ela sai do estoque como **perda**.

Exemplo, saída de 12 pacotes de pão:

| Lote | Entrou em | Validade | Saldo antes | Sai | Saldo depois |
|---|---|---|---|---|---|
| A | 05/12 | 27/12 | 10 | **10** | 0 |
| B | 01/12 | 05/02 | 10 | **2** | 8 |

O lote A entrou depois, mas vence antes, então sai primeiro. A resposta traz **duas movimentações** (uma por lote) com o mesmo `codigoOperacao`.

Se faltar estoque, a mensagem diz o que há e se existe saldo vencido parado:

```json
{ "mensagem": "Estoque insuficiente. Disponível: 3 un. Há 5 un em lotes vencidos: registre a perda deles" }
```

## Regras de negócio

### Produtos e lotes

- **SKU** único, de 3 a 30 caracteres (letras, números e hífen), gravado em maiúsculas: `lat-leite-1l` vira `LAT-LEITE-1L`.
- **SKU, unidade e "perecível" não mudam** depois do cadastro, porque o histórico inteiro depende deles. Nome, categoria, preços e estoque mínimo mudam.
- **Preço de venda ≥ preço de custo.**
- **Unidade de medida**: `UN`, `CX` e `PCT` só aceitam números inteiros; `KG`, `L` e `M` aceitam até 3 casas (1,250 kg).
- **Perecível**: toda entrada precisa ter validade. Não perecível não tem validade (e sai por FIFO).
- **Lote vencido não entra** no estoque. Um lote que vence hoje entra: vale até o fim do dia da validade.
- **Código do lote** único por produto (409 se repetir).
- **Sem custo informado na entrada**, o lote fica com o preço de custo do produto.
- Produto **só é inativado com estoque zerado**. Inativo não movimenta e sai das listas (o histórico continua).

### Movimentações

| Tipo | O que é | Quem pode | Motivo |
|---|---|---|---|
| `ENTRADA` | Mercadoria recebida: cria um lote | Admin e Operador | opcional |
| `SAIDA` | Venda ou consumo, pelos lotes em FEFO/FIFO | Admin e Operador | opcional |
| `PERDA` | Vencido, quebrado ou estragado, de um lote específico | Admin | **obrigatório** |
| `AJUSTE_POSITIVO` / `AJUSTE_NEGATIVO` | Inventário: o saldo do lote passa a ser o que foi contado | Admin | **obrigatório** |

- O **usuário responsável vem do login**, nunca do corpo da requisição: ninguém registra uma operação em nome de outro.
- A **quantidade é sempre positiva**: o tipo diz se entra ou sai.
- No ajuste, informa-se a **contagem física** (`"contagem": 8`), e não a diferença. O sistema calcula se o ajuste é positivo ou negativo. Contagem igual ao saldo não gera movimentação.

### Alertas

| Alerta | Quando |
|---|---|
| Estoque baixo | Produto ativo com estoque **abaixo** do mínimo (igual ao mínimo não alerta) |
| Vence em breve | Lote com saldo e validade **daqui a até 15 dias** (`app.alertas.dias-antecedencia`) |
| Vencido | Lote com saldo e **validade já passada**: precisa virar perda |

- A rotina `VerificadorDeAlertas` roda com `@Scheduled(cron = "0 0 7 * * *")` (todo dia às 7h, no fuso `America/Sao_Paulo`), e não manda nada quando não há alertas.
- Ela manda os alertas para **todos os `Notificador`**: o `LogNotificador` (sempre) e o `EmailNotificador` (quando `app.alertas.email.ativo=true`). Se um falha (ex.: servidor de e-mail fora do ar), os outros recebem mesmo assim.
- `GET /alertas` só consulta. `POST /alertas/verificar` (Admin) roda a rotina na hora, útil para ver o e-mail sem esperar o dia seguinte.

### Relatórios

Os dois relatórios são calculados **só a partir do histórico**: como toda mudança de estoque gera uma movimentação, o estoque em qualquer data passada é a soma, com sinal, de tudo o que aconteceu antes dela. São duas consultas com `GROUP BY produto, tipo`.

**Giro de estoque** (por produto, em quantidade):

| Coluna | Cálculo |
|---|---|
| Estoque médio | (estoque no início + estoque no fim) ÷ 2 |
| Giro | saídas ÷ estoque médio. Quanto maior, mais rápido o produto sai |
| Cobertura (dias) | estoque final ÷ (saídas ÷ dias do período): quantos dias o estoque dura nesse ritmo |
| Giro geral | custo das saídas (CMV) ÷ estoque médio em R$: o total é em valor porque não se somam quilos e unidades |

**Balanço financeiro** (em R$, pelo custo de cada lote). Em cada linha e no total, sempre fecha:

```
estoque inicial + entradas − saídas − perdas + ajustes = estoque final
```

**Formatos**: JSON (`/relatorios/giro`), CSV (`/relatorios/giro/csv`) e PDF (`/relatorios/giro/pdf`). O CSV segue o padrão do Excel em português: separador `;`, vírgula decimal e BOM para os acentos. Sem datas, o período é dos últimos 30 dias; o máximo é 366.

## Perfis e permissões

O login é por **HTTP Basic** (usuário e senha em cada requisição). As senhas ficam no banco como hash **BCrypt**. Todas as regras de acesso estão num lugar só, `config/SecurityConfig.java`:

| | Admin | Operador |
|---|:---:|:---:|
| Consultar produtos, categorias, lotes, histórico e alertas | ✅ | ✅ |
| Registrar entrada e saída | ✅ | ✅ |
| Cadastrar e alterar produtos e categorias | ✅ | ❌ |
| Registrar perda e ajuste de inventário | ✅ | ❌ |
| Relatórios e verificação de alertas na hora | ✅ | ❌ |
| Gerenciar usuários | ✅ | ❌ |

Sem login, a API responde **401**; com login mas sem permissão, **403**. Os dois no mesmo formato dos outros erros. Usuário inativo não entra, e ninguém inativa o próprio usuário (assim sempre sobra um admin).

## Como executar

Pré-requisitos: **Java 17+**, **Node 22+** e **Docker**.

### 1. Banco e e-mail (Docker)

```bash
docker compose up -d
```

Sobe o **MySQL 8.4** na porta **3307** (para não conflitar com outro MySQL na 3306) e o **Mailpit**, que recebe os e-mails de alerta.

### 2. API

```bash
cd back
./mvnw spring-boot:run
```

O Flyway cria as tabelas e, se o banco estiver vazio, a aplicação cria os dados de exemplo. A API fica em `http://localhost:8080`.

| Usuário | Senha | Perfil |
|---|---|---|
| `admin` | `admin123` | Admin |
| `operador` | `operador123` | Operador |

```bash
curl -u operador:operador123 http://localhost:8080/alertas
```

### 3. Front

```bash
cd front
npm install
npm start
```

Abra **http://localhost:4200** e entre com um dos usuários acima (os botões da tela de login preenchem sozinhos).

### 4. Ver os e-mails de alerta

Abra **http://localhost:8025** (Mailpit) e rode a verificação na hora:

```bash
curl -u admin:admin123 -X POST http://localhost:8080/alertas/verificar
```

### Outras opções

- **Sem Docker**: `./mvnw spring-boot:run -Dspring-boot.run.profiles=h2` sobe com o banco H2 em memória (os dados somem ao parar).
- **Outro MySQL**: defina `DB_URL`, `DB_USER` e `DB_PASSWORD`.
- **Front em outra porta**: libere a origem na API com a variável `CORS_ORIGENS` (ex.: `CORS_ORIGENS=http://localhost:4200,http://localhost:4201`).
- **Alertas só no log**: `ALERTAS_EMAIL=false`.
- **Zerar o banco**:

```bash
docker compose down -v
```

> As senhas de exemplo e o `app.dados-iniciais: true` são só para desenvolvimento.

## Testes

```bash
cd back
./mvnw test
```

São **59 testes** em quatro níveis, e nenhum precisa do Docker:

| Nível | Classes | O que cobre |
|---|---|---|
| **Unitário de domínio** (JUnit 5 + AssertJ, sem Spring) | `domain/ProdutoTest`, `LoteTest` | FEFO, FIFO, saída que passa de um lote para outro, lote vencido pulado, unidades inteiras e fracionadas, perda, ajuste por contagem, inativação, SKU e preços. `@Nested` por assunto e `@ParameterizedTest` para a situação da validade. |
| **Unitário de service** (Mockito) | `service/MovimentacaoServiceTest`, `RelatorioServiceTest`, `VerificadorDeAlertasTest` | A ordem das chamadas (`InOrder`: trava o produto antes de ler o lote), o que é salvo (`ArgumentCaptor`), o que nunca é salvo quando a regra barra (`never()`), as contas do giro e do balanço, e um notificador com erro não impedir os outros. |
| **Fatia web** (`@WebMvcTest` + `@WithMockUser`) | `controller/MovimentacaoControllerTest`, `relatorio/ExportadoresTest` | 401 e 403 no formato padrão, o usuário vindo do login, validação (400), regra de negócio (422) e o formato do CSV e do PDF. |
| **Integração** (`@SpringBootTest` + MockMvc + H2) | `api/KardexApiTest` | A API inteira com login de verdade (BCrypt), migrations e dados iniciais: alertas esperados, FEFO de ponta a ponta, permissões por perfil, usuário inativo, relatórios nos três formatos, o balanço fechando, o painel, o CORS para o front e **10 saídas simultâneas** num estoque de 5 (a trava pessimista deixa passar exatamente 5). |

O relógio dos testes de integração é fixo (`RelogioDeTeste`): os dados iniciais são relativos a "hoje", então os alertas e relatórios são sempre os mesmos.

### Postman

Importe `docs/postman/kardex.postman_collection.json`. São **44 requisições com 100 testes**, em ordem: **Login e perfis → Categorias → Produtos → Movimentações (FEFO) → Alertas → Relatórios → Usuários**. Cada execução cria categoria, produto, lotes e usuário com um sufixo único, então pode ser rodada várias vezes.

Pelo terminal, com o Postman CLI (e a API rodando):

```bash
postman collection run docs/postman/kardex.postman_collection.json
```

## Dados iniciais

Um mercadinho com dois meses de histórico, criado na primeira subida pela classe `DadosIniciais`, **passando pelos mesmos métodos do domínio** que a API usa, em ordem cronológica. As datas são relativas ao dia em que o banco é criado.

| Produto | Unidade | Cenário |
|---|---|---|
| Leite integral 1 L | un | 3 lotes. O primeiro **venceu com 6 unidades sobrando** (alerta de vencido); o segundo **vence em 5 dias**. Depois que o primeiro venceu, as vendas pularam para o segundo. |
| Iogurte natural 170 g | un | **Abaixo do mínimo** (14 de 20), **vence em 3 dias** e teve uma perda de embalagens estufadas. |
| Queijo muçarela | kg | Vendas fracionadas (1,25 kg, 0,98 kg...). |
| Arroz 5 kg | pct | Uma venda que **terminou um lote e começou o outro** (duas movimentações). |
| Café 500 g | pct | **Abaixo do mínimo** (10 de 15). |
| Detergente 500 ml | un | Não perecível (**FIFO**), com um **ajuste de inventário** (1 unidade a menos). |
| Banana prata | kg | **Vence em 2 dias.** |
| Água mineral, papel higiênico | un, pct | Vendas regulares, para o relatório de giro. |

Resultado na subida: **6 alertas** (2 abaixo do mínimo, 3 vencendo, 1 vencido).

## Rotas

| Método | Rota | Descrição | Perfil | Sucesso |
|---|---|---|---|---|
| GET | `/usuarios/eu` | Quem está logado | todos | 200 |
| GET | `/categorias` | Listar categorias | todos | 200 |
| POST | `/categorias` | Criar categoria (`{ "nome", "descricao" }`) | Admin | 201 |
| PUT | `/categorias/{id}` | Alterar categoria | Admin | 200 |
| DELETE | `/categorias/{id}` | Excluir categoria sem produtos | Admin | 204 |
| GET | `/produtos?categoriaId=&busca=&abaixoDoMinimo=&incluirInativos=` | Listar produtos | todos | 200 |
| GET | `/produtos/{id}` | Produto, estoque disponível, vencido, valor e **lotes na ordem de saída** | todos | 200 |
| GET | `/produtos/{id}/lotes` | Todos os lotes, inclusive os zerados | todos | 200 |
| POST | `/produtos` | Cadastrar produto | Admin | 201 |
| PUT | `/produtos/{id}` | Alterar nome, categoria, preços e mínimo | Admin | 200 |
| PATCH | `/produtos/{id}/inativar` · `/reativar` | Inativar (estoque zerado) ou reativar | Admin | 200 |
| POST | `/movimentacoes/entradas` | Entrada de lote (`{ "produtoId", "codigoLote", "validade", "quantidade", "custoUnitario", "observacao" }`) | todos | 201 |
| POST | `/movimentacoes/saidas` | Saída FEFO/FIFO (`{ "produtoId", "quantidade", "observacao" }`) | todos | 201 |
| POST | `/movimentacoes/perdas` | Perda (`{ "loteId", "quantidade", "motivo" }`) | Admin | 201 |
| POST | `/movimentacoes/ajustes` | Ajuste por contagem (`{ "loteId", "contagem", "motivo" }`) | Admin | 201 |
| GET | `/movimentacoes?inicio=&fim=&produtoId=&tipo=&usuario=&pagina=&tamanho=` | Histórico paginado (padrão: últimos 30 dias, 20 por página) | todos | 200 |
| GET | `/painel` | Totais, alertas e o movimento em R$ dos últimos 30 dias (tela inicial do front) | todos | 200 |
| GET | `/alertas` | Alertas do momento | todos | 200 |
| POST | `/alertas/verificar` | Rodar a rotina diária agora (envia log e e-mail) | Admin | 200 |
| GET | `/relatorios/giro?inicio=&fim=` | Giro de estoque (JSON); também `/giro/csv` e `/giro/pdf` | Admin | 200 |
| GET | `/relatorios/balanco?inicio=&fim=` | Balanço financeiro (JSON); também `/balanco/csv` e `/balanco/pdf` | Admin | 200 |
| GET | `/usuarios` | Listar usuários | Admin | 200 |
| POST | `/usuarios` | Criar usuário (`{ "nome", "login", "senha", "perfil" }`) | Admin | 201 |
| PATCH | `/usuarios/{id}/inativar` · `/reativar` | Inativar ou reativar | Admin | 200 |

Entradas, saídas, perdas e ajustes devolvem a operação: tipo, quantidade, estoque atual e as movimentações geradas (uma por lote).

### Erros

Todo erro devolve `{ "mensagem": "..." }`.

| Código | Quando |
|---|---|
| 400 | Campo obrigatório faltando ou valor inválido (quantidade negativa, mais casas decimais que o permitido, enum que não existe, perda sem motivo) |
| 401 | Sem login, senha errada ou usuário inativo |
| 403 | O perfil não pode fazer a operação (ex.: operador registrando perda) |
| 404 | Produto, lote, categoria ou usuário não encontrado |
| 409 | SKU, código de lote, categoria ou login repetidos |
| 422 | Regra de negócio (estoque insuficiente, lote vencido na entrada, fração em produto por unidade, preço de venda abaixo do custo, período inválido...) |

## Estrutura

```text
kardex/
├── back/                         # API Spring Boot
│   └── src/
│       ├── main/java/br/com/kardex/
│       │   ├── config/           # Segurança, relógio, agendamento, propriedades e dados iniciais
│       │   ├── controller/       # Rotas + DTOs de entrada (request) e saída (response)
│       │   ├── domain/           # Entidades, enums e regras do estoque (FEFO, validade, unidades)
│       │   ├── exception/        # Exceções da aplicação (404, 409, 422)
│       │   ├── handler/          # Converte exceções em respostas HTTP
│       │   ├── mapper/           # Entidade -> DTO
│       │   ├── notificacao/      # Notificador: log e e-mail dos alertas
│       │   ├── relatorio/        # Tabela + exportadores CSV e PDF
│       │   ├── repository/       # Spring Data JPA (trava pessimista, GROUP BY dos relatórios)
│       │   ├── security/         # Login pelo banco e respostas 401/403
│       │   └── service/          # Casos de uso, alertas (@Scheduled) e relatórios
│       ├── main/resources/db/
│       │   ├── migration/        # Schema (MySQL e H2)
│       │   └── mysql/            # Triggers que tornam o histórico imutável (só MySQL)
│       └── test/                 # Domínio, Mockito, WebMvcTest e integração
├── front/                        # Angular
│   └── src/app/
│       ├── layout/               # Menu lateral, topo e avisos
│       ├── pages/                # login, painel, produtos, produto, movimentações, alertas, relatórios...
│       ├── shared/               # Gráficos, modal, formulário de movimentação, tema, ícones, formatos
│       ├── api.service.ts        # Todas as chamadas HTTP
│       └── sessao.ts             # Login, interceptor e guardas de rota
├── docs/postman/                 # Collection do Postman
├── .github/workflows/ci.yml      # Testes da API e build do front
└── docker-compose.yaml           # MySQL + Mailpit
```

## Decisões de projeto

1. **Estoque guardado + histórico imutável**: o produto guarda o estoque atual e cada lote o seu saldo (consulta rápida; o alerta de mínimo é um `SELECT` simples), e cada operação gera movimentações com o saldo depois dela. Como o estoque só muda pelos métodos que geram a movimentação, os dois nunca se desencontram.
2. **Imutabilidade em três camadas**: no Java (sem setters, construtor visível só no pacote do domínio), no Hibernate (`@Immutable`, e o repositório estende `Repository` só com `save` e consultas: não existe `delete`) e no MySQL (triggers que recusam `UPDATE` e `DELETE`). Um erro se corrige com um ajuste, nunca editando o passado.
3. **FEFO no domínio, não no SQL**: o banco devolve os lotes com saldo, e a ordem de saída é um `Comparator` em `Lote`. Fica testável sem banco, e o `NULL` da validade tem o mesmo tratamento em qualquer banco (no MySQL, `NULL` vem primeiro num `ORDER BY`).
4. **Trava pessimista no produto**: toda movimentação começa com `SELECT ... FOR UPDATE` no produto. Duas saídas simultâneas acontecem uma depois da outra, e a segunda já vê o estoque atualizado. Perdas e ajustes chegam pelo lote: primeiro se descobre o produto (só o id), trava-se o produto e só então se lê o lote. O teste com 10 saídas simultâneas prova isso.
5. **Relatórios a partir do histórico**: o estoque numa data passada é a soma das movimentações até ela. Não há tabela de "fotografias" do estoque para manter sincronizada. Cada relatório vira uma `Tabela`, e cada formato (CSV, PDF) sabe desenhar qualquer `Tabela`: um relatório novo não mexe nos exportadores.
6. **HTTP Basic em vez de JWT**: para uma API interna, é o mais simples de entender e de testar (Postman, curl), sem token para emitir nem renovar. O custo é o BCrypt rodar a cada requisição. As regras de acesso ficam numa tabela só (`SecurityConfig`), não espalhadas em anotações.
7. **Notificadores como estratégia**: a rotina de alertas recebe uma `List<Notificador>`. O e-mail só existe quando está ligado (`@ConditionalOnProperty`), e um canal novo (Slack, Teams) é só mais uma classe.
8. **Usuário do histórico como texto**: a movimentação guarda o login, e não uma chave estrangeira para `usuario`. O histórico não depende do cadastro, e usuários são inativados, nunca apagados.
9. **Migrations comuns + específicas do MySQL**: `db/migration` roda no MySQL e no H2 dos testes; os triggers, que têm sintaxe própria do MySQL, ficam em `db/mysql`. Os testes rodam sem Docker.
10. **`BigDecimal` para quantidades e dinheiro**: quantidades com até 3 casas (`DECIMAL(15,3)`) para kg e litros, dinheiro com 2. No balanço, o estoque final é calculado das parcelas já arredondadas, para a conta fechar no centavo.
11. **Front com HTTP Basic**: o login confere usuário e senha em `GET /usuarios/eu` e guarda o cabeçalho no `sessionStorage` (some ao fechar a aba); um interceptor coloca em toda requisição. O front manda `X-Requested-With: XMLHttpRequest`, e a API então responde 401 sem o cabeçalho `WWW-Authenticate`: sem isso, o navegador abriria a janelinha de login dele por cima da tela do sistema. O menu e as rotas escondem o que o perfil não pode fazer, mas quem decide é sempre a API.
12. **Prévia do FEFO no front**: antes de confirmar uma saída, o formulário mostra quais lotes serão usados, com a mesma regra do back (pula os vencidos, consome na ordem de saída). Quem grava continua sendo a API, que recalcula tudo com o produto travado.
13. **Datas como parâmetro no domínio**: os métodos recebem um `Responsavel` (usuário + data/hora), e o "agora" vem de um `Clock` injetado. Validade, alertas e relatórios ficam testáveis sem depender do dia em que os testes rodam.
