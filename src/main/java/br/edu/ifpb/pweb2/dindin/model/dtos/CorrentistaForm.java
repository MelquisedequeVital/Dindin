package br.edu.ifpb.pweb2.dindin.model.dtos;

import br.edu.ifpb.pweb2.dindin.model.enums.Role;
import br.edu.ifpb.pweb2.dindin.validation.CadastroPeloAdmin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Dados do formulário de cadastro de correntista (público e do admin).
 * O form tem campos que não pertencem a Correntista (username, password, role),
 * por isso usamos um DTO em vez de validar a entidade.
 */
@Data
@NoArgsConstructor
public class CorrentistaForm {

    @NotBlank(message = "Campo obrigatório!")
    @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
    private String nome;

    @NotBlank(message = "Campo obrigatório!")
    @Email(message = "Informe um email válido!")
    @Size(max = 100, message = "O email deve ter no máximo 100 caracteres")
    private String username;

    @NotBlank(message = "Campo obrigatório!")
    @Size(min = 5, max = 70, message = "Senha deve ter entre 5 a 70 caracteres")
    private String password;

    /*
     * Só é validado no cadastro feito pelo admin (grupo CadastroPeloAdmin).
     * No cadastro público o controller ignora este campo e força ROLE_CORRENTISTA,
     * para ninguém conseguir se cadastrar como administrador mandando role=... no POST.
     */
    @NotNull(message = "Selecione a permissão", groups = CadastroPeloAdmin.class)
    private Role role;
}
