package br.edu.ifpb.pweb2.dindin.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.userdetails.User;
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

}
