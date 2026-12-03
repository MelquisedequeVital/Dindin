package br.edu.ifpb.pweb2.dindin.services;

import org.springframework.stereotype.Service;

import br.edu.ifpb.pweb2.dindin.model.Comentario;
import br.edu.ifpb.pweb2.dindin.model.Transacao;
import br.edu.ifpb.pweb2.dindin.repository.ComentarioRepository;
import br.edu.ifpb.pweb2.dindin.repository.ContaRepository;
import br.edu.ifpb.pweb2.dindin.repository.TransacaoRepository;

/**
 * Responde se isso vai pertencer ao usuário logado.
 * É usado nos @PreAuthorize dos controllers pelo nome "dono".
 */
@Service("dono")
public class DonoService {

    private final ContaRepository contaRepository;
    private final TransacaoRepository transacaoRepository;
    private final ComentarioRepository comentarioRepository;

    public DonoService(ContaRepository contaRepository, TransacaoRepository transacaoRepository,
            ComentarioRepository comentarioRepository) {
        this.contaRepository = contaRepository;
        this.transacaoRepository = transacaoRepository;
        this.comentarioRepository = comentarioRepository;
    }

    public boolean daConta(Long contaId, String username) {
        return contaRepository.existsByIdAndCorrentistaUserUsername(contaId, username);
    }

    public boolean daTransacao(Long transacaoId, String username) {
        return transacaoRepository.existsByIdAndContaCorrentistaUserUsername(transacaoId, username);
    }

    public boolean doComentario(Long comentarioId, String username) {
        return comentarioRepository.existsByIdAndTransacaoContaCorrentistaUserUsername(comentarioId, username);
    }

    /** Os ids vêm de campos escondidos do formulário, que podem ser alterados: confere todos. */
    public boolean podeSalvar(Transacao transacao, String username) {
        if (transacao.getConta() == null || !daConta(transacao.getConta().getId(), username)) {
            return false;
        }

        // id null = transação nova; com id, é edição e a transação original tem que ser do usuário
        if (transacao.getId() != null && !daTransacao(transacao.getId(), username)) {
            return false;
        }

        if (transacao.getComentarios() != null) {
            for (Comentario comentario : transacao.getComentarios()) {
                if (comentario.getId() != null && !doComentario(comentario.getId(), username)) {
                    return false;
                }
            }
        }
        return true;
    }
}
