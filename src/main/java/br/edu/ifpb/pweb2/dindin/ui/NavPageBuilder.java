package br.edu.ifpb.pweb2.dindin.ui;

import org.springframework.data.domain.Page;

public class NavPageBuilder {

    public static NavPage newNavPage(int currentPage, long totalItems, int totalPages, int pageSize) {
        return new NavPage(currentPage, totalItems, totalPages, pageSize);
    }

    /** Atalho: monta o NavPage direto de um Page do Spring (página volta a começar em 1). */
    public static NavPage newNavPage(Page<?> page) {
        return newNavPage(page.getNumber() + 1, page.getTotalElements(),
                page.getTotalPages(), page.getSize());
    }
}
