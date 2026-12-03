package br.edu.ifpb.pweb2.dindin.controller;

import java.security.Principal;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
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
import br.edu.ifpb.pweb2.dindin.model.dtos.GrupoOrcamento;
import br.edu.ifpb.pweb2.dindin.model.dtos.LinhaOrcamento;
import br.edu.ifpb.pweb2.dindin.model.dtos.OrcamentoAnual;
import br.edu.ifpb.pweb2.dindin.services.ContaService;
import br.edu.ifpb.pweb2.dindin.services.OrcamentoService;
import br.edu.ifpb.pweb2.dindin.services.TransacaoService;
import br.edu.ifpb.pweb2.dindin.services.UsuarioService;
import br.edu.ifpb.pweb2.dindin.ui.NavPageBuilder;
import br.edu.ifpb.pweb2.dindin.ui.Paginacao;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/contas")
public class ContaController {

    // Limites do ano aceito na URL do orçamento
    private static final int ANO_MINIMO = 1900;
    private static final int ANO_MAXIMO = 2100;

    private static final List<String> MESES = List.of("Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
            "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro");

    @Autowired
    private ContaService contaService;

    @Autowired
    private TransacaoService transacaoService;

    @Autowired 
    private UsuarioService usuarioService;

    @Autowired
    private OrcamentoService orcamentoService;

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
    @PreAuthorize("hasRole('ADMINISTRADOR') or @dono.daConta(#id, authentication.name)")
    public String extratoConta(@PathVariable("id") Long id,
            @RequestParam(name = "dataInicio", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(name = "dataFim", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(defaultValue = Paginacao.PAGINA_PADRAO_PARAM) int page,
            @RequestParam(defaultValue = Paginacao.TAMANHO_PADRAO_PARAM) int size,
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
        // Mais recentes primeiro; o id desempata transações do mesmo dia (ordem estável entre páginas).
        Pageable paging = Paginacao.pageable(page, size,
                Sort.by(Sort.Order.desc("data"), Sort.Order.desc("id")));
        Page<Transacao> pageTransacoes = transacaoService.findByContaNoPeriodo(conta, dataInicio, dataFim, paging);
        model.addAttribute("transacoes", pageTransacoes);
        model.addAttribute("navPage", NavPageBuilder.newNavPage(pageTransacoes));
        model.addAttribute("valorInvestido", optConta.get().calcularTotalInvestido());
        return "contas/extrato";
    }

    /** Orçamento geral: todas as contas do usuário logado. */
    @GetMapping("/orcamento")
    public String orcamentoGeral(@RequestParam(required = false) Integer ano, Principal principal, Model model) {
        Correntista correntista = usuarioService.findByUsername(principal.getName());
        int anoCorrente = Year.now().getValue();
        int anoEscolhido = escolherAno(ano, anoCorrente);

        model.addAttribute("orcamento", orcamentoService.gerarGeral(correntista.getId(), anoEscolhido));
        model.addAttribute("anos", orcamentoService.listarAnosGeral(correntista.getId(), anoCorrente, anoEscolhido));
        model.addAttribute("meses", MESES);
        return "contas/orcamento";
    }

    /** Orçamento de uma conta só. */
    @GetMapping("/{id}/orcamento")
    @PreAuthorize("hasRole('ADMINISTRADOR') or @dono.daConta(#id, authentication.name)")
    public String orcamentoAnual(@PathVariable("id") Long id,
            @RequestParam(required = false) Integer ano,
            Model model, RedirectAttributes redirectAttributes) {
        Optional<Conta> optConta = contaService.findById(id);

        if (optConta.isEmpty()) {
            redirectAttributes.addFlashAttribute("mensagemErro", "Conta não encontrada!");
            return "redirect:/contas";
        }

        int anoCorrente = Year.now().getValue();
        int anoEscolhido = escolherAno(ano, anoCorrente);

        model.addAttribute("conta", optConta.get());
        model.addAttribute("orcamento", orcamentoService.gerar(id, anoEscolhido));
        model.addAttribute("anos", orcamentoService.listarAnos(id, anoCorrente, anoEscolhido));
        model.addAttribute("meses", MESES);
        return "contas/orcamento";
    }

    /** Gráfico do orçamento geral: todas as contas do usuário logado. */
    @GetMapping("/orcamento/grafico")
    public String graficoOrcamentoGeral(@RequestParam(required = false) Integer ano, Principal principal,
            Model model) {
        Correntista correntista = usuarioService.findByUsername(principal.getName());
        int anoCorrente = Year.now().getValue();
        int anoEscolhido = escolherAno(ano, anoCorrente);
        OrcamentoAnual orcamento = orcamentoService.gerarGeral(correntista.getId(), anoEscolhido);

        model.addAttribute("orcamento", orcamento);
        model.addAttribute("linhas", juntarLinhas(orcamento));
        model.addAttribute("anos", orcamentoService.listarAnosGeral(correntista.getId(), anoCorrente, anoEscolhido));
        model.addAttribute("meses", MESES);
        return "contas/grafico";
    }

    /** Gráfico do orçamento de uma conta: os mesmos valores da tabela, uma linha por categoria. */
    @GetMapping("/{id}/orcamento/grafico")
    @PreAuthorize("hasRole('ADMINISTRADOR') or @dono.daConta(#id, authentication.name)")
    public String graficoOrcamento(@PathVariable("id") Long id,
            @RequestParam(required = false) Integer ano,
            Model model, RedirectAttributes redirectAttributes) {
        Optional<Conta> optConta = contaService.findById(id);

        if (optConta.isEmpty()) {
            redirectAttributes.addFlashAttribute("mensagemErro", "Conta não encontrada!");
            return "redirect:/contas";
        }

        int anoCorrente = Year.now().getValue();
        int anoEscolhido = escolherAno(ano, anoCorrente);
        OrcamentoAnual orcamento = orcamentoService.gerar(id, anoEscolhido);

        model.addAttribute("conta", optConta.get());
        model.addAttribute("orcamento", orcamento);
        model.addAttribute("linhas", juntarLinhas(orcamento));
        model.addAttribute("anos", orcamentoService.listarAnos(id, anoCorrente, anoEscolhido));
        model.addAttribute("meses", MESES);
        return "contas/grafico";
    }

    /** Junta as categorias dos três grupos em uma lista só, para o gráfico. */
    private List<LinhaOrcamento> juntarLinhas(OrcamentoAnual orcamento) {
        List<LinhaOrcamento> linhas = new ArrayList<>();
        for (GrupoOrcamento grupo : orcamento.grupos()) {
            linhas.addAll(grupo.linhas());
        }
        return linhas;
    }

    /** Sem ano na URL, ou com um ano fora do limite, usa o ano corrente. */
    private int escolherAno(Integer ano, int anoCorrente) {
        return ano != null && ano >= ANO_MINIMO && ano <= ANO_MAXIMO ? ano : anoCorrente;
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
    @PreAuthorize("hasRole('ADMINISTRADOR') or @dono.daConta(#idConta, authentication.name)")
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