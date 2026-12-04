#include "fila.hpp"
#include "lista.hpp"
#include "pilha.hpp"

#include <cassert>
#include <iostream>

int main() {
    Lista estoque;
    lista_inicializar(&estoque);
    lista_inserir_fim(&estoque, 2);
    lista_inserir_inicio(&estoque, 1);
    lista_inserir_fim(&estoque, 3);
    assert(estoque.tamanho == 3);
    assert(lista_contem(&estoque, 2));
    assert(lista_remover_inicio(&estoque) == 1);
    assert(lista_remover_inicio(&estoque) == 2);
    assert(lista_remover_inicio(&estoque) == 3);
    assert(lista_remover_inicio(&estoque) == -1);
    lista_liberar(&estoque);
    assert(estoque.cabeca == nullptr && estoque.tamanho == 0);

    Fila requisicoes;
    fila_inicializar(&requisicoes);
    fila_enfileirar(&requisicoes, 10);
    fila_enfileirar(&requisicoes, 20);
    fila_enfileirar(&requisicoes, 30);
    assert(requisicoes.tamanho == 3);
    assert(fila_espiar(&requisicoes) == 10);
    assert(fila_desenfileirar(&requisicoes) == 10);
    assert(fila_desenfileirar(&requisicoes) == 20);
    assert(fila_desenfileirar(&requisicoes) == 30);
    assert(fila_desenfileirar(&requisicoes) == -1);
    fila_liberar(&requisicoes);
    assert(requisicoes.frente == nullptr && requisicoes.cauda == nullptr);

    Pilha historico;
    pilha_inicializar(&historico);
    pilha_empilhar(&historico, 100);
    pilha_empilhar(&historico, 200);
    pilha_empilhar(&historico, 300);
    assert(historico.tamanho == 3);
    assert(pilha_espiar(&historico) == 300);
    assert(pilha_desempilhar(&historico) == 300);
    assert(pilha_desempilhar(&historico) == 200);
    assert(pilha_desempilhar(&historico) == 100);
    assert(pilha_desempilhar(&historico) == -1);
    pilha_liberar(&historico);
    assert(historico.topo == nullptr && historico.tamanho == 0);

    std::cout << "Estruturas U1: lista, fila e pilha OK\n";
    return 0;
}
