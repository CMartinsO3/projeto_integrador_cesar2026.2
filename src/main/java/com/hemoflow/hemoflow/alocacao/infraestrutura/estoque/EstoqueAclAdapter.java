package com.hemoflow.hemoflow.alocacao.infraestrutura.estoque;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.hemoflow.hemoflow.alocacao.aplicacao.BolsaIndisponivelException;
import com.hemoflow.hemoflow.alocacao.aplicacao.portas.EstoquePort;
import com.hemoflow.hemoflow.alocacao.dominio.BolsaCandidata;
import com.hemoflow.hemoflow.alocacao.dominio.BolsaRef;
import com.hemoflow.hemoflow.alocacao.dominio.Validade;
import com.hemoflow.hemoflow.dominio.Bolsa;
import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.StatusBolsa;
import com.hemoflow.hemoflow.estoque.IndiceEstoque;
import com.hemoflow.hemoflow.persistencia.BolsaRepository;

/**
 * Camada anticorrupção (ACL) entre a Alocação e o Estoque legado.
 *
 * <p>Traduz a entidade {@link Bolsa} para {@link BolsaCandidata} e usa o código de
 * lote como código legível da bolsa. "Reservar" no glossário corresponde ao status
 * {@link StatusBolsa#ALOCADA} do Estoque atual. Mantém o índice hash do Estoque
 * coerente depois do commit, como o código legado faz.</p>
 */
@Component
class EstoqueAclAdapter implements EstoquePort {

    private final BolsaRepository bolsas;
    private final IndiceEstoque indice;

    EstoqueAclAdapter(BolsaRepository bolsas, IndiceEstoque indice) {
        this.bolsas = bolsas;
        this.indice = indice;
    }

    @Override
    public List<BolsaCandidata> candidatasDisponiveis(Hemocomponente componente) {
        return bolsas.findByStatusAndHemocomponente(StatusBolsa.DISPONIVEL, componente).stream()
                .map(EstoqueAclAdapter::traduzir)
                .toList();
    }

    @Override
    public void reservar(List<BolsaRef> referencias) {
        List<Bolsa> reservadas = new ArrayList<>(referencias.size());
        for (BolsaRef ref : referencias) {
            Bolsa bolsa = bolsas.findById(ref.id())
                    .orElseThrow(() -> new BolsaIndisponivelException("Bolsa " + ref.codigo() + " não existe mais"));
            if (bolsa.getStatus() != StatusBolsa.DISPONIVEL) {
                throw new BolsaIndisponivelException("Bolsa " + ref.codigo() + " não está mais disponível (status "
                        + bolsa.getStatus() + ")");
            }
            reservadas.add(bolsa);
        }
        reservadas.forEach(bolsa -> bolsa.setStatus(StatusBolsa.ALOCADA));
        bolsas.saveAll(reservadas);
        reservadas.forEach(indice::retirarAposCommit);
    }

    @Override
    public void liberar(List<BolsaRef> referencias) {
        List<Bolsa> liberadas = bolsas.findAllById(referencias.stream().map(BolsaRef::id).toList()).stream()
                .filter(bolsa -> bolsa.getStatus() == StatusBolsa.ALOCADA)
                .toList();
        liberadas.forEach(bolsa -> bolsa.setStatus(StatusBolsa.DISPONIVEL));
        bolsas.saveAll(liberadas);
        liberadas.forEach(indice::registrarAposCommit);
    }

    static BolsaCandidata traduzir(Bolsa bolsa) {
        String codigo = bolsa.getLote() == null || bolsa.getLote().isBlank()
                ? "BOLSA-" + bolsa.getId()
                : bolsa.getLote();
        return new BolsaCandidata(new BolsaRef(bolsa.getId(), codigo), bolsa.getTipoSanguineo(),
                bolsa.getHemocomponente(), new Validade(bolsa.getDataValidade()));
    }
}
