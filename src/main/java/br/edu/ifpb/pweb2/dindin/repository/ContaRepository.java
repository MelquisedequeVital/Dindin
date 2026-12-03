package br.edu.ifpb.pweb2.dindin.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifpb.pweb2.dindin.model.Conta;
import br.edu.ifpb.pweb2.dindin.model.Correntista;


public interface ContaRepository extends JpaRepository<Conta, Long>{

    Page<Conta> findByCorrentista(Correntista correntista, Pageable pageable);

    Page<Conta> findByCorrentistaId(Long id, Pageable pageable);

    Optional<Conta> findByNumero(String numero);

    boolean existsByIdAndCorrentistaUserUsername(Long id, String username);

    Optional<Conta> findByNumeroAndCorrentistaId(String numero, Long correntistaId);
}
