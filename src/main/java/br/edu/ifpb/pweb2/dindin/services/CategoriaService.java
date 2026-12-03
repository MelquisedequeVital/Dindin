package br.edu.ifpb.pweb2.dindin.services;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import br.edu.ifpb.pweb2.dindin.model.Categoria;
import br.edu.ifpb.pweb2.dindin.model.natureza.Natureza;
import br.edu.ifpb.pweb2.dindin.repository.CategoriaRepository;
import br.edu.ifpb.pweb2.dindin.repository.NaturezaRepository;

@Service
public class CategoriaService {
    private final CategoriaRepository categoriaRepository;
    private final NaturezaRepository naturezaRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, NaturezaRepository naturezaRepository){
        this.categoriaRepository = categoriaRepository;
        this.naturezaRepository = naturezaRepository;
    }

    public List<Categoria> findAllAtivas(){
        return categoriaRepository.findByAtivoTrue();
    }

    public List<Categoria> findAll(){
        return categoriaRepository.findAll();
    }

    public Page<Categoria> findAll(Pageable pageable){
        return categoriaRepository.findAll(pageable);
    }

    public Optional<Categoria> findById(Long id){
        return categoriaRepository.findById(id);
    }

    public Categoria salvar(Categoria categoria){
        return categoriaRepository.save(categoria);
    }

    public List<Natureza> listarNaturezas(){
        return naturezaRepository.findAll(Sort.by("id"));
    }
}
