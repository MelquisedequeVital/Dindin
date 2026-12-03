package br.edu.ifpb.pweb2.dindin.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifpb.pweb2.dindin.model.dtos.CorrentistaForm;
import br.edu.ifpb.pweb2.dindin.model.enums.Role;
import br.edu.ifpb.pweb2.dindin.services.UsuarioService;
import jakarta.validation.Valid;

@Controller
public class AuthController {

    @Autowired
    public UsuarioService usuarioService;

    @GetMapping("/login")
    public String getLoginForm() {
        return "auth/form";
    }

    // @RequestMapping (e não @GetMapping) porque o acesso negado pode vir de um GET ou de um POST
    @RequestMapping("/acesso-negado")
    public String acessoNegado() {
        return "auth/acesso-negado";
    }

    @GetMapping("/cadastro")
    public String getCadastroForm(Model model) {
        model.addAttribute("correntistaForm", new CorrentistaForm());
        return "auth/cadastro";
    }

    @PostMapping("/cadastro")
    public String cadastrar(@Valid @ModelAttribute("correntistaForm") CorrentistaForm form,
            BindingResult result, // tem que vir LOGO depois do objeto validado
            RedirectAttributes redirectAttributes) {

        // Regra que depende do banco: não dá para ser anotação simples, então o
        // controller registra o erro no campo, igual a um erro de validação comum.
        if (!result.hasFieldErrors("username") && usuarioService.usuarioJaExiste(form.getUsername().trim())) {
            result.rejectValue("username", "username.duplicado", "Esse email já está em uso.");
        }

        if (result.hasErrors()) {
            // Sem redirect: nada mudou no sistema, e o forward mantém os erros e o que foi digitado.
            return "auth/cadastro";
        }

        // A role vem daqui, nunca do formulário: cadastro público é sempre correntista.
        usuarioService.cadastrar(form, Role.ROLE_CORRENTISTA);
        redirectAttributes.addFlashAttribute("mensagemSucesso", "Cadastro realizado com sucesso!");
        return "redirect:/login";
    }
}
