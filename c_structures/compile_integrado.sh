#!/bin/bash
# Compila e executa a demonstração do fluxo integrado da Unidade 2
# (hash -> compatibilidade ABO/Rh -> FEFO -> rota pelo vizinho mais próximo).
g++ -Wall -Wextra -std=c++17 fefo.cpp tabela_hash.cpp compat_abo_rh.cpp busca_ordenacao.cpp \
    roteador_vizinho.cpp main_integrado_u2.cpp -o main_integrado_u2 && ./main_integrado_u2
