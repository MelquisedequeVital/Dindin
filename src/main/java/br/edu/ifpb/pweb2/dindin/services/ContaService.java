package br.edu.ifpb.pweb2.dindin.services;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import br.edu.ifpb.pweb2.dindin.mapper.ContaMapper;
import br.edu.ifpb.pweb2.dindin.model.Conta;
import br.edu.ifpb.pweb2.dindin.model.Correntista;
import br.edu.ifpb.pweb2.dindin.model.dtos.ContaForm;
import br.edu.ifpb.pweb2.dindin.repository.ContaRepository;

@Service 
public class ContaService {

    @Autowired 
    private ContaRepository contaRepository;

    @Autowired 
    private ContaMapper contaMapper;

    public Page<Conta> findByCorrentista(Correntista correntista, Pageable pageable){
        return contaRepository.findByCorrentista(correntista, pageable);
    }

    public Optional<Conta> findById(Long id){
        return contaRepository.findById(id);
    }

    public void salvar(Conta conta){
        contaRepository.save(conta);
    }

    /*
     * A coluna conta.numero é UNIQUE na tabela inteira, então a checagem precisa ser
     * global: antes só olhava as contas do próprio correntista, e um número que outro
     * correntista já usava passava aqui e estourava erro de constraint no banco.
     */
    public boolean numeroJaExiste(String numero){
        return contaRepository.findByNumero(numero).isPresent();
    }

    public Page<Conta> findByCorrentistaId(Long id, Pageable pageable){
        return contaRepository.findByCorrentistaId(id, pageable);
    }

    public void deleteById(Long id){
        contaRepository.deleteById(id);
    }

    public Conta salvarFromDTO(ContaForm form, Correntista correntista){
        Conta conta = contaMapper.toEntity(form, correntista);
        return contaRepository.save(conta);
    }

}
