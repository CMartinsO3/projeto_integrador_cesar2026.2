# HemoFlow refatorado com DDD — implementação em código

Este documento é a parte em código do [planejamento da remodelagem](README.md). Ele aplica o ADR-001 (DDD), o ADR-002 (três camadas), o ADR-003 (monólito modular com Strangler Fig) e o ADR-004 (eventos de domínio). O ponto de partida é o contexto core **Alocação**, o mesmo do modelo tático da seção 3 do documento.

| Pedido da entrega | Onde está |
|---|---|
| Contextos e camadas | Pacote `alocacao/` com `apresentacao`, `aplicacao`, `dominio` e `infraestrutura` ([mapa abaixo](#contextos-no-código)) |
| Agregado e objetos de valor | [`Alocacao`](../../src/main/java/com/hemoflow/hemoflow/alocacao/dominio/Alocacao.java) e os VOs em `alocacao/dominio/` |
| Cenário Gherkin executando com Cucumber | [`alocacao_compatibilidade_fefo.feature`](../../src/test/resources/features/alocacao/alocacao_compatibilidade_fefo.feature), com 2 cenários e 18 passos ([saída](../evidencias/ddd/cucumber.txt)) |
| Testes unitários do domínio (TDD) na esteira | Job `testes-dominio` do [CI](../../.github/workflows/ci.yml) e gate do [deploy](../../.github/workflows/deploy.yml); RED e GREEN em commits separados |
| Versão nova no ar pelo deploy da Parte 1 | [`deploy.yml`](../../.github/workflows/deploy.yml): GitHub Actions → GHCR → Render ([como publicar](#esteira-e-deploy)) |
| Vídeo explicativo | [YouTube](https://youtu.be/XTlzpqTfU7M) (4min48s); roteiro, telas e script de demonstração em [`docs/video-ddd/`](../video-ddd/) |
| SDD (opcional) | A [especificação do contexto](#especificação-do-contexto-alocação-sdd) abaixo foi escrita antes do código e guiou os testes |

## Contextos no código

O ADR-003 manda evoluir por Strangler Fig, sem reescrever tudo de uma vez. Por isso o contexto core **Alocação** foi reescrito do zero em camadas. Os outros contextos continuam nos pacotes legados, e a Alocação conversa com eles só por portas e camadas anticorrupção (ACL).

| Bounded context | Tipo | Onde está hoje | Situação |
|---|---|---|---|
| **Alocação** | Core | `alocacao/` | **Novo, em DDD e três camadas** |
| Estoque | Suporte | `estoque/`, `dominio/Bolsa`, `persistencia/BolsaRepository` | Legado; acessado pela `EstoqueAclAdapter` |
| Requisições Hospitalares | Suporte | `api/RequisicaoController`, `dominio/Requisicao` | Legado; acessado pela `RequisicoesAclAdapter` |
| Logística e Rede | Core | `rede/`, `grafo/`, `algoritmos/`, `estoque/EntregaService` | Legado; próximo a extrair (ADR-003, fase 2) |
| Telemetria | Suporte | `estoque/MonitoramentoService`, `dominio/LeituraTemperatura` | Legado |
| Captação | Suporte | `estoque/AgendamentoService`, `dominio/Doador`, `dominio/Campanha` | Legado |
| Indicadores | Suporte | `estatistica/` | Legado |
| Identidade e Acesso | Genérico | `api/AuthController`, `config/AutorizacaoOperacionalInterceptor` | Legado |

**Shared kernel:** `TipoSanguineo` e `Hemocomponente` (em `dominio/`) são enums puros, sem JPA, usados por todos os contextos. São as únicas classes legadas que o domínio da Alocação pode importar, e uma regra ArchUnit garante isso.

## Camadas do contexto Alocação

```
alocacao/
├── apresentacao/        Camada de apresentação
│   ├── AlocacaoController        REST /api/v1/alocacoes (só DTOs, sem regra)
│   ├── AlocacaoDTOs              entrada validada (Bean Validation) e respostas
│   └── AlocacaoExceptionHandler  404 / 409 / 422 / 400
├── aplicacao/           Camada de negócio: casos de uso
│   ├── AlocarRequisicaoHandler   carrega, propõe, reserva, confirma, grava, publica
│   ├── CancelarAlocacaoHandler   cancela, libera bolsas, devolve a requisição à fila
│   ├── ConsultarAlocacoes
│   └── portas/                   EstoquePort, RequisicoesPort, PublicadorEventos
├── dominio/             Camada de negócio: modelo (Java puro)
│   ├── Alocacao                  raiz do agregado
│   ├── ItemAlocado               entidade interna
│   ├── Quantidade, Validade, JanelaEntrega, RequisicaoRef, BolsaRef,
│   │   AlocacaoId, BolsaCandidata, PedidoAlocacao        objetos de valor
│   ├── PoliticaCompatibilidadeAboRh, SelecionadorFEFO   serviços de domínio
│   ├── AlocacaoRepository        interface do repositório
│   └── eventos/                  AlocacaoConfirmada, EstoqueInsuficiente, AlocacaoCancelada
└── infraestrutura/      Camada de dados
    ├── persistencia/             AlocacaoEntity + tabela alocacao_item (JPA), AlocacaoRepositoryJpa
    ├── estoque/                  EstoqueAclAdapter  (Bolsa → BolsaCandidata)
    ├── requisicoes/              RequisicoesAclAdapter (Requisicao → PedidoAlocacao)
    └── eventos/                  PublicadorEventosSpring (ApplicationEventPublisher)
```

As dependências só descem: apresentação → aplicação → domínio, e a infraestrutura implementa as interfaces do domínio e da aplicação. O [`ArquiteturaAlocacaoTest`](../../src/test/java/com/hemoflow/hemoflow/alocacao/ArquiteturaAlocacaoTest.java) verifica sete regras a cada build. Entre elas: o domínio não importa Spring, JPA nem o código legado; a apresentação não toca em repositório; e só a infraestrutura acessa os pacotes legados. Para conferir que as regras funcionam, foi criada uma violação temporária no domínio, e três regras falharam.

A matriz ABO/Rh agora existe só no domínio (`PoliticaCompatibilidadeAboRh`). A classe legada `estoque/CompatibilidadeAboRh` delega para ela, então o índice hash e o fluxo antigo usam a mesma regra.

## Especificação do contexto Alocação (SDD)

### Modelo tático

| Bloco | Elemento | Papel |
|---|---|---|
| Agregado (raiz) | `Alocacao` | Única porta para mudar itens e status; garante as invariantes |
| Entidade interna | `ItemAlocado` | Bolsa escolhida, na posição FEFO, com tipo e validade copiados (auditoria) |
| Objetos de valor | `Quantidade`, `Validade`, `JanelaEntrega`, `RequisicaoRef`, `BolsaRef`, `AlocacaoId`, `BolsaCandidata`, `PedidoAlocacao` | Imutáveis (`record`), comparados por valor e autovalidados |
| Serviços de domínio | `PoliticaCompatibilidadeAboRh`, `SelecionadorFEFO` | Regras que não pertencem a uma só entidade |
| Repositório | `AlocacaoRepository` | Grava e lê o agregado inteiro |
| Eventos | `AlocacaoConfirmada`, `EstoqueInsuficiente`, `AlocacaoCancelada` | Fatos publicados para Logística, Estoque, Requisições e Indicadores |

A `Bolsa` pertence ao Estoque e não entra no agregado: a Alocação guarda só a `BolsaRef`. Duas alocações concorrentes disputam a reserva no Estoque. Se uma bolsa já foi reservada, a transação é desfeita e a API responde 409.

### Invariantes e onde são testadas

| # | Regra | Testes |
|---|---|---|
| I1 | Alocação proposta ou confirmada tem exatamente a quantidade pedida | `AlocacaoTest.naoPegaMaisBolsasQueOPedido`, `rejeitaEstadoQueQuebraInvariantes` |
| I2 | Todo item é do componente pedido, compatível (ABO/Rh) e válido hoje e no dia da janela | `ServicosDeDominioTest`, `AlocacaoTest.rejeitaItemIncompativel` |
| I3 | Itens em ordem FEFO (validade crescente; empate pelo código), sem bolsa repetida | `cenarioGherkinOrdenaCompativeisEValidasPorValidade`, `desempataPeloCodigo…`, `ignoraOutroComponenteEBolsaRepetida` |
| I4 | Tudo ou nada: com estoque insuficiente nenhuma bolsa é separada | `estoqueInsuficienteNaoReservaNadaEPublicaEvento`, cenário Cucumber 2 |
| I5 | Não se aloca para janela de entrega que já passou | `naoAlocaParaJanelaDeEntregaJaExpirada` |
| I6 | PROPOSTA → CONFIRMADA \| CANCELADA; CONFIRMADA → CANCELADA; cancelamento exige motivo | `naoConfirmaDuasVezes`, `naoCancelaDuasVezes`, `cancelamentoExigeMotivo` |

Regras didáticas: hemácias seguem a matriz 8×8 (27 pares compatíveis, igual à versão C++). Plasma, plaquetas e crioprecipitado exigem tipo idêntico, como o sistema já fazia.

### API do contexto

Todas as rotas exigem perfil `ADMIN` (sessão), como as demais rotas operacionais.

| Método e rota | Corpo | Respostas |
|---|---|---|
| `POST /api/v1/alocacoes` | `{"requisicaoId": 17}` | **201** alocação `CONFIRMADA` · **422** `ESTOQUE_INSUFICIENTE` (tentativa registrada) ou regra violada · **404** requisição inexistente · **409** bolsa reservada por outra alocação |
| `GET /api/v1/alocacoes/{id}` | — | **200** · **404** |
| `GET /api/v1/alocacoes?requisicaoId=17` | — | **200** com o histórico de tentativas |
| `POST /api/v1/alocacoes/{id}/cancelamento` | `{"motivo": "..."}` | **200** `CANCELADA`, bolsas de volta a `DISPONIVEL` e requisição de volta a `PENDENTE` · **422** se não estiver ativa |

## Testes

| Tipo | Classe ou arquivo | Quantidade | Tag ou suíte |
|---|---|---|---|
| Unitários do domínio (TDD) | `ObjetosDeValorTest`, `ServicosDeDominioTest`, `AlocacaoTest` | 42 | `dominio` |
| Unitários da aplicação (dublês em memória) | `AlocarRequisicaoHandlerTest` | 8 | `aplicacao` |
| Arquitetura | `ArquiteturaAlocacaoTest` (ArchUnit) | 7 regras | `arquitetura` |
| Integração HTTP → banco | `AlocacaoApiIntegrationTest` (MockMvc + H2) | 3 | — |
| Aceitação (BDD) | `alocacao_compatibilidade_fefo.feature` + `AlocacaoSteps` | 2 cenários, 18 passos | `CucumberAcceptanceTest` |
| **Suíte completa** | `./mvnw -B clean verify` | **181 testes, 0 falhas** | [evidência](../evidencias/ddd/suite-completa.txt) |

**Ciclo TDD:** os testes do domínio entraram primeiro, contra um esqueleto sem regra, no commit `test(alocacao): fase RED…`, com 41 de 42 falhando ([saída](../evidencias/ddd/tdd-red.txt)). A implementação veio no commit seguinte, `feat(alocacao): fase GREEN…`, com 42 de 42 passando ([saída](../evidencias/ddd/tdd-green.txt)).

**Cenário Gherkin:** o texto é o da seção 3 do planejamento, com uma diferença: o status esperado da bolsa reservada é `ALOCADA`, porque é o nome que o Estoque atual dá à reserva. O cenário roda de ponta a ponta: caso de uso → agregado → ACLs → H2 → eventos. A data "hoje" é fixada em 01/12/2030 por um relógio injetável.

Para rodar localmente:

```bash
./mvnw -B test "-Dgroups=dominio | aplicacao | arquitetura"   # rápido, sem Spring
./mvnw -B test -Dtest=CucumberAcceptanceTest                  # só o Gherkin
./mvnw -B clean verify                                        # tudo (relatório em target/cucumber-report.html)
```

## Esteira e deploy

A esteira é a da Parte 1, com um gate a mais para o domínio:

| Workflow | Quando roda | Jobs |
|---|---|---|
| [`ci.yml`](../../.github/workflows/ci.yml) | push em `feature/**`, `fix/**`, `chore/**`; PR para `main` | `testes-dominio` (TDD, sem Spring) → `test` (`verify` com Cucumber; relatório como artefato) → `docker-build` → `compose-smoke` (API + PostgreSQL; health, SHA em `/actuator/info`, topologia e `401` em `/api/v1/alocacoes`) |
| [`deploy.yml`](../../.github/workflows/deploy.yml) | push em `main` ou manual (rollback por `target_sha`) | `test` (domínio + `verify`) → `publish-image` (GHCR, tags SHA e `latest`, versão `2.0.0-ddd`) → `deploy` (Render Deploy Hook e espera até `/actuator/health` = UP e `/actuator/info` com o SHA) |

**Execução hospedada do CI:** [run 46708961508](https://github.com/CMartinsO3/projeto_integrador_cesar2026.2/actions/runs/46708961508), commit `4471456` (o run registra `ad43ae4`, o mesmo código antes de as mensagens dos commits serem reescritas), com os quatro jobs verdes (`testes-dominio`, `test`, `docker-build` e `compose-smoke`). A execução anterior ([46705384328](https://github.com/CMartinsO3/projeto_integrador_cesar2026.2/actions/runs/46705384328)) falhou no job de domínio. O motivo foi a suíte do Cucumber ficar vazia sob o filtro de tags; isso foi corrigido no `34f3f67`.

**Validação local do container** ([saída](../evidencias/ddd/smoke-compose-postgres.txt)): `docker compose up --build` gerou a imagem (com os 181 testes rodando no estágio de build) e subiu a API com PostgreSQL 16. Resultados: `/actuator/health` UP, `/actuator/info` com o SHA, `401` sem login e uma alocação real `201 CONFIRMADA` gravada nas tabelas `alocacao` e `alocacao_item`. Esse teste revelou um bug que já existia na `main`: o perfil `postgres` não trocava o driver do H2 e a aplicação não subia com PostgreSQL. A correção está em `application-postgres.properties`.

Para a versão nova ficar no ar:

1. No repositório, em **Settings → Environments → production**, configure os secrets `RENDER_DEPLOY_HOOK_URL` e `PUBLIC_APP_URL`.
2. Abra o PR desta branch para `main` e faça o merge depois que o CI passar.
3. O `deploy.yml` publica a imagem e só termina verde quando a URL pública responde com o SHA do merge. Copie a URL da execução para as evidências.

## Limitações conhecidas e próximos passos

- O fluxo legado `POST /api/v1/requisicoes/{id}/processar` (alocação com rota, usado pela tela de requisições) continua existindo. A próxima etapa do Strangler é fazer a Logística consumir `AlocacaoConfirmada` para calcular as rotas e, então, retirar esse fluxo.
- Uma requisição alocada pelo contexto novo e depois cancelada pelo `PATCH /requisicoes/{id}/status` legado não libera as bolsas, porque o legado só conhece as bolsas das entregas. Use `POST /api/v1/alocacoes/{id}/cancelamento`.
- Os eventos usam o barramento interno do Spring, sem Transactional Outbox. O outbox entra quando o primeiro serviço for extraído (ADR-004).
- A Alocação já tem tabelas próprias (`alocacao` e `alocacao_item`, sem chave estrangeira para outros contextos), mas ainda no mesmo schema. Separar um schema por contexto é o passo seguinte (ADR-005).
