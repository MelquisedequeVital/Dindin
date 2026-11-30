package br.edu.ifpb.pweb2.dindin.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifpb.pweb2.dindin.model.Conta;
import br.edu.ifpb.pweb2.dindin.model.Transacao;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {

    Page<Transacao> findByConta(Conta conta, Pageable pageable);
    
    List<Transacao> findByConta(Conta conta);

    boolean existsByCategoriaId(Long categoriaId);
}
