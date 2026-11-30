package br.edu.ifpb.pweb2.dindin.ui;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class NavPage {
    private int currentPage;
    private long totalItems;
    private int totalPages;
    private int pageSize;

    /** Opções do select "Itens por página" (no template: ${navPage.opcoesTamanho}). */
    public List<Integer> getOpcoesTamanho() {
        return Paginacao.OPCOES_TAMANHO;
    }
}
