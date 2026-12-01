# language: pt
# Cenário do modelo tático do contexto core Alocação (docs/arquitetura, seção 3).
# Executado de ponta a ponta: caso de uso -> agregado -> ACLs -> banco (H2) -> eventos.
# No Estoque atual, a "reserva" do glossário é o status ALOCADA da bolsa.

Funcionalidade: Alocação de bolsas para requisição hospitalar
  Para reduzir descarte e evitar incompatibilidade
  Como operador do hemocentro
  Quero que o sistema escolha bolsas compatíveis priorizando as de validade mais próxima

  Contexto:
    Dado que hoje é "01/12/2030"
    E o estoque possui as bolsas de hemácias disponíveis:
      | bolsa    | tipo | validade   |
      | BOL-0007 | A+   | 20/12/2030 |
      | BOL-0042 | O-   | 05/12/2030 |
      | BOL-0101 | B+   | 03/12/2030 |
      | BOL-0150 | A+   | 30/11/2030 |

  Cenário: Alocar bolsas compatíveis respeitando FEFO
    Dado que o Hospital da Restauração abriu a requisição "REQ-17"
      | tipo receptor | componente | quantidade | janela de entrega |
      | A+            | Hemácias   | 2          | 01/12/2030 14:00  |
    Quando o operador solicitar a alocação da requisição "REQ-17"
    Então a alocação deve ser confirmada com as bolsas na ordem:
      | ordem | bolsa    | tipo |
      | 1     | BOL-0042 | O-   |
      | 2     | BOL-0007 | A+   |
    E a bolsa "BOL-0101" não deve ser considerada por ser incompatível com A+
    E a bolsa "BOL-0150" não deve ser considerada por estar vencida
    E as bolsas alocadas devem ficar com status "ALOCADA" no estoque
    E a requisição "REQ-17" deve ficar com status "ALOCADA"
    E o evento "AlocacaoConfirmada" deve ser publicado para a Logística

  Cenário: Estoque insuficiente não reserva nenhuma bolsa
    Dado que o Hospital da Restauração abriu a requisição "REQ-18"
      | tipo receptor | componente | quantidade | janela de entrega |
      | O-            | Hemácias   | 2          | 01/12/2030 14:00  |
    Quando o operador solicitar a alocação da requisição "REQ-18"
    Então a alocação deve ser recusada por estoque insuficiente com 1 de 2 bolsas
    E nenhuma bolsa do estoque deve ser reservada
    E a requisição "REQ-18" deve ficar com status "AGUARDANDO_ESTOQUE"
    E o evento "EstoqueInsuficiente" deve ser publicado para a Logística
