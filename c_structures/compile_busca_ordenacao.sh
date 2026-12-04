#!/bin/bash
# Compila e executa o teste das buscas e ordenações (Unidade 2)
g++ -Wall -Wextra -std=c++11 busca_ordenacao.cpp teste_busca_ordenacao.cpp -o teste_busca_ordenacao && ./teste_busca_ordenacao
