package br.edu.ifpb.pweb2.dindin.model.dtos;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Orçamento de um ano.
 *
 * @param vazio true quando não há nenhuma transação no ano
 */
public record OrcamentoAnual(int ano, boolean vazio, List<GrupoOrcamento> grupos) {

    /**
     * Saldo de cada um dos 12 meses: entradas - saídas - investimentos.
     * Quem decide o sinal é a natureza, a mesma regra do saldo do extrato.
     */
    public List<BigDecimal> saldosPorMes() {
        return IntStream.range(0, LinhaOrcamento.MESES_DO_ANO)
                .mapToObj(mes -> grupos.stream()
                        .map(grupo -> grupo.natureza().aplicarImpactoFinanceiro(grupo.totaisPorMes().get(mes)))
                        .reduce(BigDecimal.ZERO, BigDecimal::add))
                .toList();
    }

    public BigDecimal saldoDoAno() {
        return saldosPorMes().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
