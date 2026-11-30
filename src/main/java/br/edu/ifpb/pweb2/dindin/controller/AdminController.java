package br.edu.ifpb.pweb2.dindin.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifpb.pweb2.dindin.model.Categoria;
import br.edu.ifpb.pweb2.dindin.model.Conta;
import br.edu.ifpb.pweb2.dindin.model.Correntista;
import br.edu.ifpb.pweb2.dindin.model.enums.Role;
import br.edu.ifpb.pweb2.dindin.services.CategoriaService;
import br.edu.ifpb.pweb2.dindin.services.ContaService;
import br.edu.ifpb.pweb2.dindin.services.UsuarioService;
import br.edu.ifpb.pweb2.dindin.ui.NavPageBuilder;
import br.edu.ifpb.pweb2.dindin.ui.Paginacao;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ContaService contaService;

    @Autowired
    private CategoriaService categoriaService;

    @GetMapping("/correntistas")
    public String listaCorrentista(Model model,
            @RequestParam(defaultValue = Paginacao.PAGINA_PADRAO_PARAM) int page,
            @RequestParam(defaultValue = Paginacao.TAMANHO_PADRAO_PARAM) int size) {
        Pageable paging = Paginacao.pageable(page, size, Sort.by("nome"));
        Page<Correntista> pageCorrentistas = usuarioService.findAll(paging);

        model.addAttribute("correntistas", pageCorrentistas);
        model.addAttribute("navPage", NavPageBuilder.newNavPage(pageCorrentistas));
        return "admin/correntistas/lista";
    }

    @GetMapping("/correntistas/novo")
    public String formNovoCorrentista(Model model) {
        model.addAttribute("correntista", new Correntista());
        model.addAttribute("roles", List.of(Role.values()));
        return "admin/correntistas/form";
    }

    @PostMapping("/correntistas")
    public String adicionarCorrentista(Correntista usuario, String username, String password,
            Role role, RedirectAttributes attr) {

        if (usuarioService.usuarioJaExiste(username)) {
            attr.addFlashAttribute("mensagemUsernameInvalido", "Esse username já existe, pense em outro");
            return "redirect:/admin/correntistas/novo";
        }

        usuarioService.cadastrar(usuario, username, password, role);
        return "redirect:/admin/correntistas";
    }

    @GetMapping("correntista/{id}/contas")
    public String acessarContadeCorrentista(@PathVariable("id") Long idCorrentista, Model model,
            @RequestParam(defaultValue = Paginacao.PAGINA_PADRAO_PARAM) int page,
            @RequestParam(defaultValue = Paginacao.TAMANHO_PADRAO_PARAM) int size) {
        Correntista usuarioVisualizado = usuarioService.findById(idCorrentista);

        Pageable paging = Paginacao.pageable(page, size, Sort.by("descricao"));
        Page<Conta> pageContas = contaService.findByCorrentistaId(idCorrentista, paging);

        model.addAttribute("contas", pageContas);
        model.addAttribute("navPage", NavPageBuilder.newNavPage(pageContas));
        model.addAttribute("usuarioSendoVisualizado", usuarioVisualizado);
        return "contas/lista";
    }

    @GetMapping("/categorias")
    public String listaCategorias(Model model) {
        model.addAttribute("categorias", categoriaService.findAllOrdenadas());
        return "admin/categorias/lista";
    }

    @GetMapping("/categorias/nova")
    public String formNovaCategoria(Model model){
        model.addAttribute("categoria", new Categoria());
        model.addAttribute("naturezas", categoriaService.listarNaturezas());
        return "admin/categorias/form";
    }

    @GetMapping("/categorias/{id}/editar")
    public String formEditarCategoria(@PathVariable("id") Long id, Model model, RedirectAttributes attr){
        Optional<Categoria> categoria = categoriaService.findById(id);

        if(categoria.isEmpty()){
            attr.addFlashAttribute("mensagemErro", "Categoria não encontrada.");
            return "redirect:/admin/categorias";
        }

        model.addAttribute("categoria", categoria.get());
        model.addAttribute("naturezas", categoriaService.listarNaturezas());
        return "admin/categorias/form";
    }

    @PostMapping("/categorias")
    public String salvarCategoria(Categoria categoria, Model model, RedirectAttributes attr){
        boolean edicao = categoria.getId() != null;

        if(edicao && categoriaService.findById(categoria.getId()).isEmpty()){
            attr.addFlashAttribute("mensagemErro", "Categoria não encontrada.");
            return "redirect:/admin/categorias";
        }

        if(categoria.getNome() == null || categoria.getNome().isBlank() || categoria.getNatureza() == null){
            model.addAttribute("mensagemErro", "Informe o nome e a natureza da categoria.");
            model.addAttribute("naturezas", categoriaService.listarNaturezas());
            return "admin/categorias/form";
        }

        categoriaService.salvar(categoria);
        attr.addFlashAttribute("mensagemSucesso", edicao ? "Categoria atualizada com sucesso." : "Categoria cadastrada com sucesso.");
        return "redirect:/admin/categorias";
    }

    @PostMapping("/categorias/{id}/excluir")
    public String excluirCategoria(@PathVariable("id") Long id, RedirectAttributes attr){
        try {
            categoriaService.excluir(id);
            attr.addFlashAttribute("mensagemSucesso", "Categoria excluída com sucesso.");
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("mensagemErro", e.getMessage());
        }
        return "redirect:/admin/categorias";
    }



    
}
