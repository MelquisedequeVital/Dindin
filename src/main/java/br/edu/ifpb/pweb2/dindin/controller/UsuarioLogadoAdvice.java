package br.edu.ifpb.pweb2.dindin.controller;

import java.security.Principal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import br.edu.ifpb.pweb2.dindin.model.Correntista;
import br.edu.ifpb.pweb2.dindin.repository.UsuarioRepository;

/**
 * Coloca o nome do correntista logado no Model de TODAS as páginas,
 * para o header mostrar o nome em vez do username (e-mail).
 */
@ControllerAdvice
public class UsuarioLogadoAdvice {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @ModelAttribute("nomeUsuarioLogado")
    public String nomeUsuarioLogado(Principal principal) {
        if (principal == null) {
            return null; // páginas públicas: ninguém logado
        }
        return usuarioRepository.findByUserUsername(principal.getName())
                .map(Correntista::getNome)
                .orElse(principal.getName());
    }
}
