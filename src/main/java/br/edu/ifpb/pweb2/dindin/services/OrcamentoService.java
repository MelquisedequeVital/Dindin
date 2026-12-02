package br.edu.ifpb.pweb2.dindin.services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifpb.pweb2.dindin.model.Categoria;
import br.edu.ifpb.pweb2.dindin.model.dtos.GrupoOrcamento;
import br.edu.ifpb.pweb2.dindin.model.dtos.LinhaOrcamento;
import br.edu.ifpb.pweb2.dindin.model.dtos.OrcamentoAnual;
import br.edu.ifpb.pweb2.dindin.model.natureza.Natureza;
import br.edu.ifpb.pweb2.dindin.repository.CategoriaRepository;
import br.edu.ifpb.pweb2.dindin.repository.SomaMensal;
import br.edu.ifpb.pweb2.dindin.repository.TransacaoRepository;

@Service
public class OrcamentoService {

    /** Naturezas na ordem dos ids do data.sql (1 Entrada, 2 Saída, 3 Investimento); dentro delas, o campo ordem. */
    private static final Sort ORDEM_DAS_LINHAS = Sort.by("natureza.id", "ordem", "id");

    private final TransacaoRepository transacaoRepository;
    private final CategoriaRepository categoriaRepository;

    public OrcamentoService(TransacaoRepository transacaoRepository, CategoriaRepository categoriaRepository) {
        this.transacaoRepository = transacaoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    /** Orçamento de uma conta. */
    @Transactional(readOnly = true)
    public OrcamentoAnual gerar(Long contaId, int ano) {
        return montar(ano, transacaoRepository.somarPorCategoriaEMes(contaId, primeiroDia(ano), ultimoDia(ano)));
    }

    /** Orçamento geral: todas as contas do correntista somadas. */
    @Transactional(readOnly = true)
    public OrcamentoAnual gerarGeral(Long correntistaId, int ano) {
        return montar(ano, transacaoRepository.somarTodasAsContas(correntistaId, primeiroDia(ano), ultimoDia(ano)));
    }

    private LocalDate primeiroDia(int ano) {
        return LocalDate.of(ano, 1, 1);
    }

    private LocalDate ultimoDia(int ano) {
        return LocalDate.of(ano, 12, 31);
    }

    private OrcamentoAnual montar(int ano, List<SomaMensal> somas) {
        Map<Long, List<SomaMensal>> somasPorCategoria = somas.stream()
                .collect(Collectors.groupingBy(SomaMensal::getCategoriaId));

        // LinkedHashMap mantém as naturezas na ordem em que aparecem na consulta
        Map<String, GrupoOrcamento> grupoPorNatureza = new LinkedHashMap<>();

        for (Categoria categoria : categoriaRepository.findAll(ORDEM_DAS_LINHAS)) {
            List<SomaMensal> somasDaCategoria = somasPorCategoria.getOrDefault(categoria.getId(), List.of());

            // categoria inativa só aparece se tiver transação no ano
            if (!Boolean.TRUE.equals(categoria.getAtivo()) && somasDaCategoria.isEmpty()) {
                continue;
            }

            LinhaOrcamento linha = new LinhaOrcamento(categoria.getNome());
            for (SomaMensal soma : somasDaCategoria) {
                linha.definirValor(soma.getMes(), soma.getTotal());
            }

            Natureza natureza = categoria.getNatureza();
            grupoPorNatureza
                    .computeIfAbsent(natureza.getNome(),
                            nome -> new GrupoOrcamento(tituloDoGrupo(nome), natureza, new ArrayList<>()))
                    .linhas().add(linha);
        }

        return new OrcamentoAnual(ano, somas.isEmpty(), List.copyOf(grupoPorNatureza.values()));
    }

    /** Anos do seletor, do mais novo para o mais antigo: os que têm transação, o corrente e o escolhido. */
    public Collection<Integer> listarAnos(Long contaId, int anoCorrente, int anoEscolhido) {
        return juntarAnos(transacaoRepository.buscarAnosComTransacao(contaId), anoCorrente, anoEscolhido);
    }

    /** Igual ao de cima, para o orçamento geral. */
    public Collection<Integer> listarAnosGeral(Long correntistaId, int anoCorrente, int anoEscolhido) {
        return juntarAnos(transacaoRepository.buscarAnosDoCorrentista(correntistaId), anoCorrente, anoEscolhido);
    }

    private Collection<Integer> juntarAnos(List<Integer> anosComTransacao, int anoCorrente, int anoEscolhido) {
        TreeSet<Integer> anos = new TreeSet<>(Comparator.reverseOrder());
        anos.addAll(anosComTransacao);
        anos.add(anoCorrente);
        anos.add(anoEscolhido);
        return anos;
    }

    /** "Saída" vira "SAÍDAS". */
    private String tituloDoGrupo(String natureza) {
        return natureza.toUpperCase() + "S";
    }
}
