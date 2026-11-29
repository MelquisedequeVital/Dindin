package br.edu.ifpb.pweb2.dindin.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifpb.pweb2.dindin.model.Correntista;
import br.edu.ifpb.pweb2.dindin.model.enums.Role;
import br.edu.ifpb.pweb2.dindin.services.UsuarioService;

@Controller
public class AuthController {

    @Autowired
    public UsuarioService usuarioService;

    @GetMapping("/login")
    public String getLoginForm() {
        return "auth/form";
    }


    @GetMapping("/cadastro")
    public String getCadastroForm(Correntista usuario, Model model){
        model.addAttribute("usuario", new Correntista());
        return "auth/cadastro";
    }

    @PostMapping("/cadastro")
    public String cadastrar(Correntista usuario, String username, String password,
                        RedirectAttributes redirectAttributes){
        if(usuarioService.usuarioJaExiste(username)) {
            redirectAttributes.addFlashAttribute("mensagemErro","Esse email já está em uso.");
            return "redirect:/cadastro";
        }

        usuarioService.cadastrar(usuario,username, password, Role.ROLE_CORRENTISTA);
        redirectAttributes.addFlashAttribute("mensagemSucesso","Cadastro realizado com sucesso!");
        return "redirect:/login";
    }
}
