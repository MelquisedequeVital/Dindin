package br.edu.ifpb.pweb2.dindin.repository;

import java.math.BigDecimal;

/** Uma linha do resultado de somarPorCategoriaEMes: quanto uma categoria somou em um mês. */
public interface SomaMensal {

    Long getCategoriaId();

    /** De 1 (janeiro) a 12 (dezembro). */
    Integer getMes();

    BigDecimal getTotal();
}
