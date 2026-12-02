package br.edu.ifpb.pweb2.dindin.model.dtos;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import lombok.Getter;

/** Uma linha da tabela do orçamento: a categoria e o valor dela em cada mês. */
@Getter
public class LinhaOrcamento {

    private static final int MESES_DO_ANO = 12;

    private final String categoria;

    /** Posição 0 = janeiro ... posição 11 = dezembro. Começa tudo com zero. */
    private final List<BigDecimal> valores =
            new ArrayList<>(Collections.nCopies(MESES_DO_ANO, BigDecimal.ZERO));

    public LinhaOrcamento(String categoria) {
        this.categoria = categoria;
    }

    /** @param mes de 1 (janeiro) a 12 (dezembro) */
    public void definirValor(int mes, BigDecimal valor) {
        valores.set(mes - 1, valor);
    }

    public BigDecimal getTotal() {
        return valores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
