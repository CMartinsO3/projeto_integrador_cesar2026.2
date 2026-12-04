#ifndef BUSCA_ORDENACAO_HPP
#define BUSCA_ORDENACAO_HPP
#include <cstddef>
/*
 * Contrato comum: pré — n >= 0 e, se n > 0, v aponta para pelo menos n ints.
 * Buscas: pós — devolvem um índice i com v[i] == chave, ou -1 se não houver;
 *   não alteram v. Na binária, com repetidos, qualquer índice da chave vale.
 * Ordenações: pós — v[0..n-1] fica em ordem crescente, no próprio vetor
 *   (merge_sort usa vetores auxiliares temporários, liberados ao final).
 */
int busca_sequencial(const int* v, int n, int chave);
int busca_binaria(const int* v, int n, int chave); // vetor deve estar crescente
void bubble_sort(int* v, int n);
void selection_sort(int* v, int n);
void insertion_sort(int* v, int n);
void merge_sort(int* v, int n);
#endif
