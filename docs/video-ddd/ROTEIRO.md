# 🎬 Roteiro do screencast: HemoFlow refatorado com DDD (~10 minutos)

## Antes de gravar (uns 10 minutos antes)

1. **Docker Desktop aberto.** Num PowerShell na pasta do projeto, suba a aplicação com PostgreSQL. Na primeira vez leva uns 5 minutos, porque o build roda os 181 testes:
   ```powershell
   .\docs\video-ddd\demo.ps1 -Preparar
   ```
2. **Abas do navegador**, nesta ordem:
   - o PR: https://github.com/CMartinsO3/projeto_integrador_cesar2026.2/pull/32 (aba *Checks* e aba *Commits*);
   - a aba **Actions** do repositório (execução do CI e, depois do merge, a do CD);
   - se o deploy já tiver rodado, a URL pública + `/actuator/info`;
   - `docs/arquitetura/diagramas/02-mapa-de-contextos.svg` e `03-modelo-tatico-alocacao.svg`.
3. **No VS Code**, deixe abertos:
   - `src/main/java/com/hemoflow/hemoflow/alocacao/dominio/Alocacao.java`
   - `src/main/java/com/hemoflow/hemoflow/alocacao/dominio/Quantidade.java` e `Validade.java`
   - `src/test/resources/features/alocacao/alocacao_compatibilidade_fefo.feature`
   - `src/test/java/com/hemoflow/hemoflow/alocacao/ArquiteturaAlocacaoTest.java`
   - `.github/workflows/ci.yml`
4. **Gravação com microfone:** use a Ferramenta de Captura (`Win + Shift + R`, ativar o microfone) ou o Clipchamp (Gravar → Tela).
5. Aumente a fonte do terminal e do VS Code (`Ctrl` + `+`) para ficar legível no vídeo.

> As falas são sugestão. Fale com as suas palavras, sem ler. Durante a gravação, o script `demo.ps1` executa cada demonstração e espera um **Enter** antes de seguir.

---

### 0:00 – 0:30 · Abertura (PR #32 na tela)
> "Olá, professor. Sou o Ruan, do grupo do HemoFlow, nosso sistema de distribuição de hemocomponentes. Neste vídeo eu mostro a refatoração com DDD em código: os contextos e as camadas, o agregado e os objetos de valor, um cenário Gherkin executando com Cucumber, os testes unitários do domínio rodando na esteira e a versão nova publicada pelo deploy da Parte 1."

### 0:30 – 1:30 · Por que refatorar (mapa de contextos)
Mostre `02-mapa-de-contextos.svg`.
> "O HemoFlow era um monólito organizado por camada técnica. Uma mesma palavra, como Hospital, tinha significados diferentes, e as regras ficavam espalhadas: tinha controller acessando o banco direto. No planejamento nós dividimos o sistema em oito bounded contexts. Os mais críticos são a Alocação, que decide quais bolsas atendem cada pedido, e a Logística. Seguindo o ADR-003, não reescrevemos tudo de uma vez. Usei Strangler Fig: o contexto core Alocação foi reescrito do zero, e os outros continuam no código legado. Eles conversam por portas e camadas anticorrupção."

### 1:30 – 3:00 · Contextos e camadas no código (VS Code, árvore de pastas)
Expanda `src/main/java/.../alocacao/` no explorador do VS Code.
> "O contexto fica no pacote `alocacao`, com quatro pastas. `apresentacao` tem o controller REST e os DTOs, sem nenhuma regra. `aplicacao` tem os casos de uso, como o `AlocarRequisicaoHandler`, e as portas, que são interfaces para o Estoque, para as Requisições e para publicar eventos. `dominio` é Java puro: o agregado, os objetos de valor e os serviços de domínio. E `infraestrutura` é a camada de dados: o mapeamento JPA e os adaptadores anticorrupção que traduzem a Bolsa do estoque legado para o modelo da Alocação."

Abra `ArquiteturaAlocacaoTest.java`.
> "Para essas fronteiras não ficarem só no papel, eu escrevi sete regras com ArchUnit que rodam em todo build. Por exemplo: o domínio não pode importar Spring nem JPA, e o controller não pode acessar repositório. Para testar as regras, eu coloquei uma violação de propósito, e o build quebrou."

### 3:00 – 5:00 · Agregado e objetos de valor (VS Code)
Abra `Alocacao.java` e role até o Javadoc das invariantes.
> "Este é o agregado `Alocacao`, a única porta para mudar uma alocação. Ele garante seis invariantes. Toda bolsa tem que ser compatível pela matriz ABO/Rh e estar válida. Os itens ficam em ordem FEFO, primeiro a que vence antes. É tudo ou nada: se não há bolsas suficientes, nenhuma é separada. Não se aloca para uma janela de entrega que já passou. E as mudanças de status seguem regras fixas."

Mostre o método `propor` e depois `confirmar`.
> "O `propor` usa dois serviços de domínio: a política de compatibilidade e o selecionador FEFO. Se faltar estoque, a alocação nasce com status ESTOQUE_INSUFICIENTE e registra um evento. O `confirmar` muda o status e registra o evento AlocacaoConfirmada, que a Logística vai consumir."

Abra `Quantidade.java` e `Validade.java`.
> "Os objetos de valor são records imutáveis que validam a si mesmos. Uma Quantidade nunca é zero, e a Validade sabe dizer se a bolsa está vencida num dia. Dois com o mesmo valor são iguais. A Bolsa não entra no agregado: ela pertence ao Estoque, e aqui guardamos só a referência."

### 5:00 – 6:15 · TDD: RED e GREEN (terminal → `demo.ps1`, passos 1 e 2)
No terminal: `.\docs\video-ddd\demo.ps1`
> "O domínio foi feito com TDD. Primeiro entrou um commit só com os testes e um esqueleto sem regra: era a fase RED, com 41 de 42 testes falhando. Depois veio o commit GREEN com a implementação."

(passo 1 mostra os commits) → Enter → (passo 2 roda os testes)
> "Aqui eu rodo os testes unitários do domínio, da aplicação e da arquitetura. Eles não sobem o Spring nem o banco, por isso rodam em segundos. São esses mesmos que a esteira roda num job próprio."

### 6:15 – 7:30 · Gherkin com Cucumber (VS Code + `demo.ps1`, passo 3)
Mostre o `.feature`.
> "Este é o cenário Gherkin do nosso planejamento. Hoje é primeiro de dezembro de 2030, e o estoque tem quatro bolsas de hemácias. O Hospital da Restauração pede duas bolsas A+. O esperado é que o sistema escolha a O− primeiro, porque vence antes, e depois a A+. A B+ fica de fora por ser incompatível, e a outra A+ por estar vencida. Também conferimos que as bolsas foram reservadas e que o evento foi publicado. O segundo cenário é o de estoque insuficiente."

Enter no terminal (passo 3).
> "O Cucumber executa o cenário de ponta a ponta: o caso de uso, o agregado, os adaptadores e o banco. Dois cenários e dezoito passos aprovados."

### 7:30 – 8:30 · Esteira CI/CD (VS Code `ci.yml` + aba Checks do PR)
> "A esteira é a da Parte 1, com um gate a mais. O primeiro job roda os testes do domínio. Depois vem o verify completo com o Cucumber, o build da imagem Docker e um smoke test com PostgreSQL de verdade. No PR os quatro jobs estão verdes. O deploy da Parte 1 repete os testes como gate, publica a imagem no GitHub Container Registry e aciona o Render."

### 8:30 – 9:40 · Versão nova no ar (`demo.ps1`, passo 4, + URL pública)
Enter no terminal (passo 4).
> "Aqui a aplicação está rodando no container com PostgreSQL. O `/actuator/info` mostra a versão e o commit. Sem login, a rota nova devolve 401. Depois de entrar como administrador, eu abro uma requisição de duas bolsas e peço a alocação: 201, confirmada, com as bolsas em ordem FEFO. Um pedido de 99 bolsas recebe 422, por estoque insuficiente. Por fim, cancelo a primeira alocação, e as bolsas voltam para o estoque. No banco aparecem as tabelas do contexto Alocação."

Se o deploy já rodou, mostre a aba do workflow CD verde e a URL pública com `/actuator/info`:
> "E esta é a versão publicada pelo deploy: o SHA do `/actuator/info` é o mesmo do commit do merge."

### 9:40 – 10:00 · Encerramento
> "Resumindo: o contexto core Alocação agora segue DDD em três camadas, com o agregado protegendo as regras, testado com TDD e com um cenário Gherkin executável, tudo validado na esteira e publicado pelo deploy. Os próximos passos são a Logística consumir os eventos e cada contexto ganhar seu próprio schema. Obrigado!"

---

## Depois de gravar
```powershell
.\docs\video-ddd\demo.ps1 -Encerrar
```
Isso derruba os containers e apaga o volume de demonstração.
