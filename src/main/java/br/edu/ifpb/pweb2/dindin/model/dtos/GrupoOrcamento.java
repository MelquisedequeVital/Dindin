package br.edu.ifpb.pweb2.dindin.model.dtos;

import java.util.List;

/** Seção da tabela do orçamento: uma natureza (ex.: ENTRADAS) e as linhas das suas categorias. */
public record GrupoOrcamento(String titulo, List<LinhaOrcamento> linhas) {
}
