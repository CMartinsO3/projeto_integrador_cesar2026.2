#!/bin/bash
# Compila e executa o teste do roteador pelo vizinho mais próximo (Unidade 2)
# O teste usa assert: sem saída de erro e código 0 significa que todos os casos passaram.
g++ -Wall -Wextra -std=c++11 roteador_vizinho.cpp teste_roteador.cpp -o teste_roteador && ./teste_roteador && echo "Roteador: OK"
