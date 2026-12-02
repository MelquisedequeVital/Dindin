package br.edu.ifpb.pweb2.dindin.model.dtos;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;

import br.edu.ifpb.pweb2.dindin.model.natureza.Natureza;

/** Seção da tabela do orçamento: uma natureza (ex.: ENTRADAS) e as linhas das suas categorias. */
public record GrupoOrcamento(String titulo, Natureza natureza, List<LinhaOrcamento> linhas) {

    /** Soma das categorias do grupo em cada um dos 12 meses. */
    public List<BigDecimal> totaisPorMes() {
        return IntStream.range(0, LinhaOrcamento.MESES_DO_ANO)
                .mapToObj(mes -> linhas.stream()
                        .map(linha -> linha.getValores().get(mes))
                        .reduce(BigDecimal.ZERO, BigDecimal::add))
                .toList();
    }

    public BigDecimal total() {
        return totaisPorMes().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
