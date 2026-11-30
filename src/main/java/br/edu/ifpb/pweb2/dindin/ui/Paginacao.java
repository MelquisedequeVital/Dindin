package br.edu.ifpb.pweb2.dindin.ui;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Regras de paginação do projeto inteiro em um lugar só.
 * Nenhum controller deve ter "1", "5" ou "50" soltos: usam estas constantes.
 */
public final class Paginacao {

    /** Primeira página na visão do usuário (a URL começa em 1, o Spring em 0). */
    public static final int PRIMEIRA_PAGINA = 1;

    /** Quantos itens aparecem por página quando a URL não diz. */
    public static final int TAMANHO_PADRAO = 5;

    /** Menor tamanho aceito (evita size=0 ou negativo). */
    public static final int TAMANHO_MINIMO = 1;

    /** Maior tamanho aceito (evita ?size=1000000 puxar a tabela inteira). */
    public static final int TAMANHO_MAXIMO = 50;

    /** Opções do <select> "Itens por página". */
    public static final List<Integer> OPCOES_TAMANHO = List.of(5, 10, 15, 25);

    /*
     * O defaultValue do @RequestParam exige uma CONSTANTE String em tempo de compilação.
     * "" + constante_int é uma expressão constante para o compilador, então funciona
     * na anotação e continua amarrado ao int acima (mudou lá, muda aqui).
     */
    public static final String PAGINA_PADRAO_PARAM = "" + PRIMEIRA_PAGINA;
    public static final String TAMANHO_PADRAO_PARAM = "" + TAMANHO_PADRAO;

    private Paginacao() {
        // classe utilitária: não instanciar
    }

    /**
     * Converte page/size vindos da URL (página começando em 1) em um Pageable
     * do Spring (página começando em 0), corrigindo valores inválidos.
     */
    public static Pageable pageable(int page, int size, Sort sort) {
        int paginaSegura = Math.max(page, PRIMEIRA_PAGINA);
        int tamanhoSeguro = Math.min(Math.max(size, TAMANHO_MINIMO), TAMANHO_MAXIMO);
        return PageRequest.of(paginaSegura - 1, tamanhoSeguro, sort);
    }
}
