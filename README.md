# 🩸 HemoFlow — Gestão e Distribuição de Hemocomponentes

> **Plataforma web para gestão inteligente de estoque, compatibilidade, roteirização e monitoramento da cadeia fria de hemocomponentes.**

---

## 📖 Sobre o Projeto

O **HemoFlow** é uma aplicação web desenvolvida em **Java com Spring Boot** voltada a apoiar a rede de distribuição de sangue. Inspirado no fluxo operacional da **Hemorrede/SUS** (*centros de coleta → hemocentros de processamento/estoque → hospitais*), o sistema visa solucionar gargalos operacionais críticos no transporte e armazenamento de hemoderivados.

### ⚠️ O Problema Central
A distribuição de hemocomponentes exige entregar a bolsa certa (**compatível e válida**), no lugar certo, dentro da janela de tempo adequada e sob controle rígido de temperatura. Falhas nesse processo resultam em:
* Desabastecimento de emergência em hospitais;
* Descarte de bolsas por vencimento de validade;
* Risco direto à vida dos pacientes.

### 💡 A Solução
O HemoFlow unifica em uma única plataforma web:
1. **Gestão e Alocação de Estoque:** Controle por tipo sanguíneo e componente, alocando bolsas compatíveis prioritariamente por validade (**FEFO** — *First Expired, First Out*).
2. **Roteirização Inteligente:** Cálculo de rotas otimizadas de distribuição, respeitando restrições de tempo e especificidades da **cadeia fria**.
3. **Painel de Monitoramento (Telemetria):** *Dashboards* para acompanhamento em tempo real do estoque/demanda, telemetria simulada de temperatura e status da rede de transporte.

---

## 🛠️ Tecnologias e Conceitos Utilizados

* **Backend / Aplicação Web:** Java, Spring Boot
* **Estruturas de Dados & Algoritmos:**
  * **Grafos e Caminhos Mínimos:** Roteirização e logística de entregas
  * **Lista, Fila e Pilha (Unidade 1):** estoque de bolsas, requisições em ordem de chegada e histórico de operações — [detalhes](./docs/estruturas-u1.md)
  * **Unidade 2:** buscas sequencial, binária e por hash; Bubble, Selection, Insertion e Merge Sort; FEFO por inserção ordenada; índice de estoque por tabela hash; matriz ABO/Rh; e roteamento pelo vizinho mais próximo — [algoritmos e equivalência C++/Java](./docs/algoritmos-u2.md)
* **Análise & Estatística:** estatística descritiva (posição, dispersão, histograma, boxplot), série temporal e regressão, intervalos de confiança, teste de hipótese, Bayes, Poisson, Binomial e Normal aplicados a estoque, demanda e cadeia fria — painel em `/estatisticas` e [documentação](./docs/estatistica.md)
* **Infraestrutura & Redes:** Concorrência, CI/CD, Nuvem e Simulação de Telemetria/Comunicação de Rede

---

## 🎯 Limites e Escopo do Projeto

Para garantir um escopo controlado e seguro, o projeto adota os seguintes limites:
* **Dados Sintéticos:** Sem dados reais de doadores ou pacientes (aderência à LGPD).
* **Compatibilidade Didática:** Lógica de compatibilidade ABO/Rh voltada ao contexto acadêmico (não substitui protocolos clínicos formais).
* **Telemetria Simulada:** Dados de GPS e sensores de temperatura são gerados via simulação de software.
* **Isolamento:** Sistema independente, sem integração com sistemas oficiais do SUS/Hemorrede.

---

## 👥 Integrantes do Grupo

| Foto | Nome | E-mail (School) | Função / Responsabilidade | Redes / Contatos |
| :---: | :--- | :--- | :--- | :--- |
| <img src="https://github.com/github.png" width="80" height="80" style="border-radius: 50%;"> | **Bruna Tiburtino** | bft@cesar.school | *Frontend / Dashboards* | [![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=flat&logo=linkedin&logoColor=white)](https://linkedin.com) [![GitHub](https://img.shields.io/badge/GitHub-100000?style=flat&logo=github&logoColor=white)](https://github.com) |
| <img src="https://github.com/github.png" width="80" height="80" style="border-radius: 50%;"> | **Caio Martins Oliveira** | cmo3@cesar.school | *SO / Pipeline* | [![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=flat&logo=linkedin&logoColor=white)](https://linkedin.com) [![GitHub](https://img.shields.io/badge/GitHub-100000?style=flat&logo=github&logoColor=white)](https://github.com) |
| <img src="https://github.com/github.png" width="80" height="80" style="border-radius: 50%;"> | **Cauã Henrique Melo Almeida** | chma@cesar.school | *RSD / Topologia* | [![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=flat&logo=linkedin&logoColor=white)](https://linkedin.com) [![GitHub](https://img.shields.io/badge/GitHub-100000?style=flat&logo=github&logoColor=white)](https://github.com) |
| <img src="https://github.com/github.png" width="80" height="80" style="border-radius: 50%;"> | **João Felipe Bonifácio Barros da Silva** | jfbbs@cesar.school | *Estatística / Front* | [![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=flat&logo=linkedin&logoColor=white)](https://linkedin.com/in/joão-felipe-bonifácio00) [![GitHub](https://img.shields.io/badge/GitHub-100000?style=flat&logo=github&logoColor=white)](https://github.com) |
| <img src="https://github.com/github.png" width="80" height="80" style="border-radius: 50%;"> | **Luís Felipe Carneiro da Silva** | lfcs2@cesar.school | *SO / Deploy* | [![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=flat&logo=linkedin&logoColor=white)](https://linkedin.com) [![GitHub](https://img.shields.io/badge/GitHub-100000?style=flat&logo=github&logoColor=white)](https://github.com) |
| <img src="https://github.com/github.png" width="80" height="80" style="border-radius: 50%;"> | **Luís Henrique Vilas Boas Silva de Sousa** | lhvbss@cesar.school | *Infraestrutura / Telemetria* | [![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=flat&logo=linkedin&logoColor=white)](https://linkedin.com) [![GitHub](https://img.shields.io/badge/GitHub-100000?style=flat&logo=github&logoColor=white)](https://github.com) |
| <img src="https://github.com/github.png" width="80" height="80" style="border-radius: 50%;"> | **Priscila Pontes Martins da Cunha** | rpmc@cesar.school | *RSD / API* | [![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=flat&logo=linkedin&logoColor=white)](https://linkedin.com) [![GitHub](https://img.shields.io/badge/GitHub-100000?style=flat&logo=github&logoColor=white)](https://github.com) |
| <img src="https://github.com/github.png" width="80" height="80" style="border-radius: 50%;"> | **Rafael Medeiros Machado Dias** | rmmd@cesar.school | *Estatística & Regras de Negócio* | [![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=flat&logo=linkedin&logoColor=white)](https://linkedin.com) [![GitHub](https://img.shields.io/badge/GitHub-100000?style=flat&logo=github&logoColor=white)](https://github.com) |
| <img src="https://github.com/github.png" width="80" height="80" style="border-radius: 50%;"> | **Ruan Carlos Oliveira da Silva** | rcos3@cesar.school | *Backend / Grafos* | [![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=flat&logo=linkedin&logoColor=white)](https://linkedin.com) [![GitHub](https://img.shields.io/badge/GitHub-100000?style=flat&logo=github&logoColor=white)](https://github.com) |

### 🔄 Membros Anteriores / Novos

> Preencher apenas se houver entrada ou saída de integrantes ao longo do projeto. Caso não haja, manter a tabela abaixo vazia/indicada como "Não houve alterações".

| Nome | E-mail (School) | Data de Entrada | Data de Saída |
| :--- | :--- | :--- | :--- |
| — | — | — | — |

---

## 📦 Entregas

> Cada entrega possui sua própria seção abaixo, com os links para os artefatos e screenshots correspondentes.

### 🚀 Entrega 01

* **Histórias de Usuário**:
  📄 [Histórias de Usuário](./docs/historia-usuarios.md)
* **Protótipo Lo-Fi (Figma)**:
  🎨 [Protótipo Lo-Fi no Figma](https://brand-chisel-23480165.figma.site/)
* **Screencast de apresentação do protótipo**:
  🎥 [Vídeo no YouTube](https://youtu.be/CSTc0O8W5v8)

### 🚀 Entrega 02

## 🎥 Vídeos Demonstrativos

### 📋 Histórias de Usuário Implementadas

> **História 1: Construção de Rota pelo Vizinho Mais Próximo**
> * *Como* administrador logístico da Hemorrede
> * *Eu quero* construir uma rota entre a origem do pedido e o destino escolhendo o vizinho ainda não visitado com menor tempo em cada etapa
> * *Para que* as bolsas de sangue sejam entregues dentro do tempo limite da cadeia fria, garantindo a viabilidade do hemocomponente.

> **História 2: Alocação Inteligente de Estoque (FEFO)**
> * *Como* gestor de estoque do banco de sangue
> * *Eu quero* que o sistema aloque automaticamente as bolsas compatíveis mais próximas da data de vencimento (FEFO) para atender a uma requisição
> * *Para que* possamos minimizar o descarte de sangue por validade expirada e otimizar o uso do estoque.

### Demonstração de uso (histórias implementadas)

Screencast mostrando a aplicação Spring Boot em execução, demonstrando o funcionamento das histórias de usuário implementadas nesta etapa.

📺 **Assista no YouTube:** [Link do vídeo](https://youtu.be/-sY4YpXX600)

### Explicação do código

Screencast com a explicação do código da aplicação Spring Boot, cobrindo a implementação das histórias de usuário desenvolvidas.

📺 **Assista no YouTube:** [Link do vídeo](https://www.youtube.com/watch?v=TkPm2lFM_Es)

## 🚀 Entrega 3

### 📋 Histórias de Usuário Implementadas

> **História: Criação de Requisição Hospitalar**
> * *Como* responsável hospitalar
> * *Eu quero* criar uma requisição informando tipo sanguíneo, componente, quantidade necessária e janela de entrega
> * *Para que* o hemocentro saiba o que preciso e possa atendê-la.

> **História: Consulta de Status da Requisição**
> * *Como* responsável hospitalar
> * *Eu quero* consultar o status da minha requisição (pendente, alocada, em trânsito, entregue)
> * *Para que* eu saiba quando o componente vai chegar sem precisar ligar para o hemocentro.

### Demonstração de uso (histórias implementadas)

Screencast mostrando, pelo Swagger (`/docs`), a aplicação Spring Boot em execução: criação de uma requisição hospitalar, validação de campos obrigatórios, consulta por lista, por ID e por status, e a alocação de bolsas para o pedido.

📺 **Assista no YouTube:** [Link do vídeo](https://youtu.be/TbLK2uS_g5k)

### Explicação do código

Screencast com a explicação do código da aplicação Spring Boot, cobrindo a implementação das histórias de criação de requisição e consulta de status: Controller, DTOs, Service, entidade, Repository, tratamento de erros e regras de transição de status.

📺 **Assista no YouTube:** [Link do vídeo](https://youtu.be/O2WbMlvpl-Q)

### 🚀 Entrega 4

### 📋 Histórias de Usuário Implementadas

> **História 8: Monitoramento de Rede**
> * *Como* gestor de operações
> * *Eu quero* visualizar o status de conectividade dos dispositivos de telemetria em um painel
> * *Para que* eu saiba se estou recebendo dados confiáveis durante o trajeto.

> **História 9: Indicadores de Estoque e Demanda**
> * *Como* gestor
> * *Eu quero* visualizar indicadores estatísticos de estoque e demanda por tipo sanguíneo
> * *Para que* eu possa antecipar riscos de desabastecimento antes que aconteçam.

### Demonstração de uso (histórias implementadas)

Screencast mostrando a aplicação em execução: indicadores de estoque e demanda na página inicial, na sala de operações e na análise estatística, criação de uma requisição hospitalar refletida nos indicadores e, no monitoramento de rede, alteração manual do status dos dispositivos (Instável, Offline e Online) e envio de heartbeat pelo Swagger.

📺 **Assista no YouTube:** [Link do vídeo](https://youtu.be/F8dCcsg-74Y)

### Explicação do código

Screencast com a aplicação Spring Boot em execução, mostrando o comportamento das histórias de monitoramento de rede e de indicadores de estoque e demanda: painel de dispositivos, endpoint de heartbeat e análise estatística.

📺 **Assista no YouTube:** [Link do vídeo](https://youtu.be/rMbS_oYdPL8)

### 🚀 Demonstração Final

📺 **Assista no YouTube:** [Link do vídeo](https://youtu.be/xlbxofelSpA)

### 🚀 Entrega U2 — Remodelagem em código (DDD)

O planejamento da remodelagem ([docs/arquitetura](./docs/arquitetura/README.md)) agora existe em código, a partir do contexto core **Alocação**. Detalhes em [docs/arquitetura/implementacao-ddd.md](./docs/arquitetura/implementacao-ddd.md).

📺 **Vídeo explicativo:** [HemoFlow refatorado com DDD no YouTube](https://youtu.be/XTlzpqTfU7M) (4min48s)

🔀 **Pull request:** [#32 — Remodelagem DDD](https://github.com/CMartinsO3/projeto_integrador_cesar2026.2/pull/32)

* **Contextos e camadas:** `alocacao/` com `apresentacao`, `aplicacao`, `dominio` e `infraestrutura`. Os outros contextos continuam nos pacotes legados (Strangler Fig) e são acessados por camadas anticorrupção. Sete regras ArchUnit verificam as dependências a cada build.
* **Agregado e objetos de valor:** `Alocacao` com as invariantes I1–I6, `ItemAlocado`, VOs `Quantidade`, `Validade`, `JanelaEntrega`, `BolsaRef`, `RequisicaoRef`, `AlocacaoId`, `PedidoAlocacao` e `BolsaCandidata`, serviços `PoliticaCompatibilidadeAboRh` e `SelecionadorFEFO`, e eventos `AlocacaoConfirmada`, `EstoqueInsuficiente` e `AlocacaoCancelada`.
* **Gherkin + Cucumber:** [alocacao_compatibilidade_fefo.feature](./src/test/resources/features/alocacao/alocacao_compatibilidade_fefo.feature), com 2 cenários e 18 passos aprovados ([saída](./docs/evidencias/ddd/cucumber.txt)).
* **TDD na esteira:** 42 testes unitários do domínio, com commits RED ([saída](./docs/evidencias/ddd/tdd-red.txt)) e GREEN ([saída](./docs/evidencias/ddd/tdd-green.txt)) separados. Eles rodam no job `testes-dominio` do CI e no gate do deploy. A suíte completa tem 181 testes ([saída](./docs/evidencias/ddd/suite-completa.txt)).
* **Deploy:** esteira da Parte 1 (`ci.yml` + `deploy.yml`: GitHub Actions → GHCR → Render, com verificação do SHA em `/actuator/info`).
* **API nova:** `POST /api/v1/alocacoes`, `GET /api/v1/alocacoes/{id}`, `GET /api/v1/alocacoes?requisicaoId=` e `POST /api/v1/alocacoes/{id}/cancelamento` (perfil ADMIN).

<!--
### 🚀 Entrega 02
* Artefato 1: [link]
* Artefato 2: [link]
-->

---

## ⚙️ Como Executar o Projeto

### Pré-requisitos
* **Java JDK** 17 ou superior
* **Maven** (ou o wrapper `mvnw` / `mvnw.cmd` do projeto)
* **Git**
* **Docker** (opcional, para o deploy inicial)

### Instalação e execução local

```bash
git clone https://github.com/CMartinsO3/projeto_integrador_cesar2026.2
cd projeto_integrador_cesar2026.2
./mvnw spring-boot:run
```

No Windows: `.\mvnw.cmd spring-boot:run`

A aplicação sobe em [http://localhost:8080](http://localhost:8080) com dados sintéticos (topologia da malha, bolsas e uma requisição).

### Pipeline / deploy inicial

* **CI:** GitHub Actions em `.github/workflows/ci.yml`. Roda os testes do domínio (`-Dgroups="dominio | aplicacao | arquitetura"`), depois `./mvnw -B verify` com Cucumber, o build da imagem e um smoke test com PostgreSQL.
* **CD:** `.github/workflows/deploy.yml`. Em push na `main`, roda os testes, publica a imagem no GHCR e aciona o Render, esperando `/actuator/info` responder com o SHA. Precisa dos secrets `RENDER_DEPLOY_HOOK_URL` e `PUBLIC_APP_URL` no environment `production`.
* **Container (API + PostgreSQL):**

```bash
cp .env.example .env
docker compose up --build
```

### Endpoints da etapa 3–4
# 2. Entrar na pasta do projeto
$ cd hemoflow

| Recurso | Método | Rota |
|---|---|---|
| Painel | GET | `/` |
| Topologia (nós + ligações) | GET | `/api/v1/topologia` |
| Nós da malha | GET/POST | `/api/v1/nos-rede` |
| Rota gulosa pelo vizinho mais próximo | GET | `/api/v1/rotas/vizinho-mais-proximo?origemId=&destinoId=` |
| Bolsas | GET/POST | `/api/v1/bolsas` |
| Requisições | GET/POST | `/api/v1/requisicoes` |
| Processamento integrado (hash, compatibilidade, FEFO e rota) | POST | `/api/v1/requisicoes/{id}/processar` |
| Alocação (compatibilidade, FEFO e disponibilidade de rota) | POST | `/api/v1/requisicoes/{id}/alocar` |
| Alocação DDD (contexto core, agregado `Alocacao`) | POST/GET | `/api/v1/alocacoes`, `/api/v1/alocacoes/{id}`, `/api/v1/alocacoes/{id}/cancelamento` |
| Health e versão implantada | GET | `/actuator/health`, `/actuator/info` |
| H2 Console | GET | `/h2-console` (JDBC: `jdbc:h2:mem:hemoflow`) |

Exemplo de rota Hemocentro → Hospital C (via nó intermediário, 35 min):

```bash
curl "http://localhost:8080/api/v1/rotas/vizinho-mais-proximo?origemId=1&destinoId=4"
```
