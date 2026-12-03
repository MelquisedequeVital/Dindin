package br.edu.ifpb.pweb2.dindin.repository;


import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.ifpb.pweb2.dindin.model.Conta;
import br.edu.ifpb.pweb2.dindin.model.Transacao;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {

    Page<Transacao> findByConta(Conta conta, Pageable pageable);
    

    Page<Transacao> findByContaAndDataBetween(Conta conta, LocalDate inicio, LocalDate fim, Pageable pageable);

    boolean existsByCategoriaId(Long categoriaId);

    boolean existsByIdAndContaCorrentistaUserUsername(Long id, String username);

    /** Soma as transações da conta no período, agrupadas por categoria e mês. */
    @Query("""
            select t.categoria.id as categoriaId, month(t.data) as mes, sum(t.valor) as total
            from Transacao t
            where t.conta.id = :contaId and t.data between :inicio and :fim
            group by t.categoria.id, month(t.data)
            """)
    List<SomaMensal> somarPorCategoriaEMes(@Param("contaId") Long contaId,
            @Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim);

    /** Igual à de cima, mas somando todas as contas do correntista. */
    @Query("""
            select t.categoria.id as categoriaId, month(t.data) as mes, sum(t.valor) as total
            from Transacao t
            where t.conta.correntista.id = :correntistaId and t.data between :inicio and :fim
            group by t.categoria.id, month(t.data)
            """)
    List<SomaMensal> somarTodasAsContas(@Param("correntistaId") Long correntistaId,
            @Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim);

    /** Anos em que a conta tem pelo menos uma transação. */
    @Query("select distinct year(t.data) from Transacao t where t.conta.id = :contaId")
    List<Integer> buscarAnosComTransacao(@Param("contaId") Long contaId);

    /** Anos em que o correntista tem transação em qualquer uma das suas contas. */
    @Query("select distinct year(t.data) from Transacao t where t.conta.correntista.id = :correntistaId")
    List<Integer> buscarAnosDoCorrentista(@Param("correntistaId") Long correntistaId);
}
