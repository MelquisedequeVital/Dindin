package br.edu.ifpb.pweb2.dindin.services;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import br.edu.ifpb.pweb2.dindin.model.Conta;
import br.edu.ifpb.pweb2.dindin.model.Transacao;
import br.edu.ifpb.pweb2.dindin.repository.TransacaoRepository;

@Service 
public class TransacaoService {
   
    private final TransacaoRepository transacaoRepository;

    public TransacaoService(TransacaoRepository transacaoRepository){
        this.transacaoRepository = transacaoRepository;
    }

    public Transacao salvar(Transacao transacao){
        return transacaoRepository.save(transacao);
    }

    public Optional<Transacao> findById(Long id){
        return transacaoRepository.findById(id);
    }

    public Page<Transacao> findByConta(Conta conta, Pageable pageable) {
        return transacaoRepository.findByConta(conta, pageable);
    }

    public Page<Transacao> findByContaNoPeriodo(Conta conta, LocalDate inicio, LocalDate fim, Pageable pageable) {
        return transacaoRepository.findByContaAndDataBetween(conta, inicio, fim, pageable);
    }
 
    public void excluir(Long id) {
        transacaoRepository.deleteById(id);
    }

    
}
