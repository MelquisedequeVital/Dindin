package br.edu.ifpb.pweb2.dindin.controller;

import java.security.Principal;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifpb.pweb2.dindin.model.Conta;
import br.edu.ifpb.pweb2.dindin.model.Correntista;
import br.edu.ifpb.pweb2.dindin.model.Transacao;
import br.edu.ifpb.pweb2.dindin.model.dtos.ContaForm;
import br.edu.ifpb.pweb2.dindin.services.ContaService;
import br.edu.ifpb.pweb2.dindin.services.TransacaoService;
import br.edu.ifpb.pweb2.dindin.services.UsuarioService;
import br.edu.ifpb.pweb2.dindin.ui.NavPageBuilder;
import br.edu.ifpb.pweb2.dindin.ui.Paginacao;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/contas")
public class ContaController {

    @Autowired
    private ContaService contaService;

    @Autowired
    private TransacaoService transacaoService;

    @Autowired 
    private UsuarioService usuarioService;

    @GetMapping
    public String listaContas(Principal principal, Model model,
            @RequestParam(defaultValue = Paginacao.PAGINA_PADRAO_PARAM) int page,
            @RequestParam(defaultValue = Paginacao.TAMANHO_PADRAO_PARAM) int size) {
        Correntista correntista = usuarioService.findByUsername(principal.getName());

        Pageable paging = Paginacao.pageable(page, size, Sort.by("descricao"));
        Page<Conta> pageContas = contaService.findByCorrentista(correntista, paging);

        model.addAttribute("contas", pageContas);
        model.addAttribute("navPage", NavPageBuilder.newNavPage(pageContas));
        return "contas/lista";
    }

    @GetMapping("/nova")
    public String contaForm(Model model) {
        model.addAttribute("contaForm", new ContaForm());
        return "contas/form";
    }

    @GetMapping("/{id}")
    public String extratoConta(@PathVariable("id") Long id, Model model,
            RedirectAttributes redirectAttributes,
            @RequestParam(defaultValue = Paginacao.PAGINA_PADRAO_PARAM) int page,
            @RequestParam(defaultValue = Paginacao.TAMANHO_PADRAO_PARAM) int size) {
        Optional<Conta> optConta = contaService.findById(id);
        if (optConta.isEmpty()) {
            redirectAttributes.addFlashAttribute("mensagemErro", "Conta não encontrada!");
            return "redirect:/contas";
        }

        Conta conta = optConta.get();
        model.addAttribute("conta", conta);
        model.addAttribute("valorTotalGasto", optConta.get().calcularSaldo());
        // Mais recentes primeiro; o id desempata transações do mesmo dia (ordem estável entre páginas).
        Pageable paging = Paginacao.pageable(page, size,
                Sort.by(Sort.Order.desc("data"), Sort.Order.desc("id")));
        Page<Transacao> pageTransacoes = transacaoService.findByConta(conta, paging);
        model.addAttribute("transacoes", pageTransacoes);
        model.addAttribute("navPage", NavPageBuilder.newNavPage(pageTransacoes));
        model.addAttribute("valorInvestido", optConta.get().calcularTotalInvestido());
        return "contas/extrato";
    }

    @PostMapping
    public String addConta(Principal principal, @Valid @ModelAttribute("contaForm") ContaForm contaForm,
            BindingResult result, RedirectAttributes attr) {

        if (!result.hasFieldErrors("numero") && contaService.numeroJaExiste(contaForm.getNumero())) {
            result.rejectValue("numero", "numero.duplicado", "Conta existente, digite outro número");
        }

        if (result.hasErrors()) {
            return "contas/form"; // sem redirect: volta o form com os erros e o que foi digitado
        }

        Correntista correntista = usuarioService.findByUsername(principal.getName());
        contaService.salvarFromDTO(contaForm, correntista);
        attr.addFlashAttribute("mensagemSucesso", "Conta cadastrada com sucesso!");
        return "redirect:/contas";
    }

    @PostMapping("/{id}/deletar")
    public String deletarConta(@PathVariable("id") Long idConta, HttpServletRequest request) {
        Optional<Conta> optConta = contaService.findById(idConta);

        if (optConta.isPresent()) {
            Long ownerId = optConta.get().getCorrentista().getId();
            contaService.deleteById(idConta);
            if (request.isUserInRole("ADMINISTRADOR")) {
                return "redirect:/admin/correntista/" + ownerId + "/contas";
            }
        }
        return "redirect:/contas";
    }
}