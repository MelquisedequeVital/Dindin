package br.edu.ifpb.pweb2.dindin.controller;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifpb.pweb2.dindin.model.Conta;
import br.edu.ifpb.pweb2.dindin.model.Correntista;
import br.edu.ifpb.pweb2.dindin.model.dtos.ContaForm;
import br.edu.ifpb.pweb2.dindin.services.ContaService;
import br.edu.ifpb.pweb2.dindin.services.TransacaoService;
import br.edu.ifpb.pweb2.dindin.services.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;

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
    public String listaContas(Principal principal, Model model) {
        Correntista correntista = usuarioService.findByUsername(principal.getName());
        List<Conta> listaContas = contaService.findByCorrentista(correntista);
        model.addAttribute("contas", listaContas);
        return "contas/lista";
    }

    @GetMapping("/nova")
    public String contaForm(Model model) {
        model.addAttribute("contaForm", new ContaForm());
        return "contas/form";
    }

    @GetMapping("/{id}")
    public String extratoConta(@PathVariable("id") Long id,
            @RequestParam(name = "dataInicio", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(name = "dataFim", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            Model model, RedirectAttributes redirectAttributes) {
        Optional<Conta> optConta = contaService.findById(id);
        if (optConta.isEmpty()) {
            redirectAttributes.addFlashAttribute("mensagemErro", "Conta não encontrada!");
            return "redirect:/contas";
        }

        // UC07: sem período informado, exibe o extrato do mês corrente
        LocalDate hoje = LocalDate.now();
        if (dataInicio == null) {
            dataInicio = hoje.withDayOfMonth(1);
        }
        if (dataFim == null) {
            dataFim = hoje.withDayOfMonth(hoje.lengthOfMonth());
        }
        if (dataInicio.isAfter(dataFim)) {
            model.addAttribute("mensagemErro", "A data inicial não pode ser posterior à data final.");
            dataInicio = hoje.withDayOfMonth(1);
            dataFim = hoje.withDayOfMonth(hoje.lengthOfMonth());
        }

        Conta conta = optConta.get();
        model.addAttribute("conta", conta);
        model.addAttribute("valorTotalGasto", optConta.get().calcularSaldo());
        model.addAttribute("dataInicio", dataInicio);
        model.addAttribute("dataFim", dataFim);
        model.addAttribute("transacoes", transacaoService.findByContaNoPeriodo(conta, dataInicio, dataFim));
        model.addAttribute("valorInvestido", optConta.get().calcularTotalInvestido());
        return "contas/extrato";
    }

    @PostMapping
    public String addConta(Principal principal, ContaForm contaForm, RedirectAttributes attr) {
        Correntista correntista = usuarioService.findByUsername(principal.getName());

        if (contaForm.getNumero() == null || contaForm.getNumero().trim().isEmpty()) {
            attr.addFlashAttribute("mensagemContaInvalida", "Número da conta obrigatório");
            return "redirect:/contas/nova";
        }

         if (contaService.contaJaExiste(contaForm.getNumero(), correntista.getId())) {
            attr.addFlashAttribute("mensagemContaInvalida", "Conta existente, digite outro número");
            return "redirect:/contas/nova";
        }

       
        contaService.salvarFromDTO(contaForm, correntista);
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