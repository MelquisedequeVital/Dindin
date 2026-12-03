package br.edu.ifpb.pweb2.dindin.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.JdbcUserDetailsManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifpb.pweb2.dindin.model.Correntista;
import br.edu.ifpb.pweb2.dindin.model.dtos.CorrentistaForm;
import br.edu.ifpb.pweb2.dindin.model.enums.Role;
import br.edu.ifpb.pweb2.dindin.repository.UserRepository;
import br.edu.ifpb.pweb2.dindin.repository.UsuarioRepository;

@Service
public class UsuarioService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcUserDetailsManager userDetailsManager;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private SessionRegistry sessionRegistry;

    public Correntista findByUsername(String username) {
        return usuarioRepository.findByUserUsername(username).get();

    }

    public Page<Correntista> findAll(Pageable pageable) {
        return usuarioRepository.findAll(pageable);
    }

    public void save(Correntista usuario) {
        usuarioRepository.save(usuario);
    }

    public boolean usuarioJaExiste(String username) {
        return userDetailsManager.userExists(username);
    }

    public Correntista findById(Long id) {
        return usuarioRepository.findById(id).get();
    }

    /** Cadastro a partir do formulário já validado (o controller decide a role). */
    @Transactional
    public void cadastrar(CorrentistaForm form, Role role) {
        Correntista correntista = new Correntista();
        correntista.setNome(form.getNome().trim());
        cadastrar(correntista, form.getUsername().trim(), form.getPassword(), role);
    }

    @Transactional
    public void cadastrar(Correntista correntista, String username, String senha, Role role) {
        userDetailsManager.createUser(
                User.withUsername(username)
                .password(passwordEncoder.encode(senha))
                .authorities(role.name()).build());

        correntista.setUser(userRepository.findById(username).get());
        usuarioRepository.save(correntista);
    }

    /** Bloqueado = enabled false: o Spring Security recusa o login. */
    @Transactional
    public void bloquear(Long id) {
        Correntista correntista = buscarParaBloqueio(id);
        boolean admin = correntista.getUser().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(Role.ROLE_ADMINISTRADOR.name()));
        if (admin) {
            throw new IllegalStateException("Um administrador não pode ser bloqueado.");
        }

        correntista.getUser().setEnabled(false);
        userRepository.saveAndFlush(correntista.getUser());
        encerrarSessoes(correntista.getUser().getUsername());
    }

    @Transactional
    public void desbloquear(Long id) {
        Correntista correntista = buscarParaBloqueio(id);
        correntista.getUser().setEnabled(true);
        userRepository.save(correntista.getUser());
    }

    private Correntista buscarParaBloqueio(Long id) {
        return usuarioRepository.findById(id)
                .filter(c -> c.getUser() != null)
                .orElseThrow(() -> new IllegalStateException("Correntista não encontrado."));
    }

    /** Sem isso, quem já estivesse logado continuaria usando o sistema até sair. */
    private void encerrarSessoes(String username) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails usuario && usuario.getUsername().equals(username)) {
                sessionRegistry.getAllSessions(principal, false).forEach(SessionInformation::expireNow);
            }
        }
    }

}
