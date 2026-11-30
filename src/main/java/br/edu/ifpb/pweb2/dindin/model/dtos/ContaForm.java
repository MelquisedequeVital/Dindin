package br.edu.ifpb.pweb2.dindin.model.dtos;

import java.math.BigDecimal;

import br.edu.ifpb.pweb2.dindin.model.enums.TipoConta;
import br.edu.ifpb.pweb2.dindin.validation.CamposCartaoCredito;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@CamposCartaoCredito // limite e dia de fechamento obrigatórios quando tipoConta = CREDITO
public class ContaForm {

    @NotBlank(message = "Campo obrigatório!")
    // {0,6}: vazio passa aqui e quem reclama é só o @NotBlank (evita duas mensagens para o mesmo erro)
    @Pattern(regexp = "\\d{0,6}", message = "Informe um número de até 6 dígitos")
    private String numero;

    @NotBlank(message = "Campo obrigatório!")
    @Size(max = 100, message = "A descrição deve ter no máximo 100 caracteres")
    private String descricao;

    @NotNull(message = "Selecione o tipo da conta")
    private TipoConta tipoConta;

    // @DecimalMin/@Digits ignoram null: a obrigatoriedade só vale para cartão (ver @CamposCartaoCredito)
    @DecimalMin(value = "0.01", message = "O limite deve ser maior que zero")
    @Digits(integer = 10, fraction = 2, message = "Informe um valor com até 2 casas decimais")
    private BigDecimal limiteCredito;

    @Min(value = 1, message = "O dia de fechamento deve estar entre 1 e 31")
    @Max(value = 31, message = "O dia de fechamento deve estar entre 1 e 31")
    private Integer diaFechamento;
}
