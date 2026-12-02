package br.edu.ifpb.pweb2.dindin.model.dtos;

import java.util.List;

/**
 * Orçamento de uma conta em um ano.
 *
 * @param vazio true quando a conta não tem nenhuma transação no ano
 */
public record OrcamentoAnual(int ano, boolean vazio, List<GrupoOrcamento> grupos) {
}
