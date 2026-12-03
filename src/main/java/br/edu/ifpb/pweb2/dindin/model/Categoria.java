package br.edu.ifpb.pweb2.dindin.model;

import java.math.BigDecimal;

import br.edu.ifpb.pweb2.dindin.model.enums.Movimento;
import br.edu.ifpb.pweb2.dindin.model.natureza.Natureza;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Entity
@Data
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Campo obrigatório!")
    @Size(max = 50, message = "O nome deve ter no máximo 50 caracteres")
    private String nome;

    @NotNull(message = "Selecione a natureza")
    @ManyToOne
    @JoinColumn(name = "natureza_id")
    private Natureza natureza;
    private Boolean ativo = true;

    @NotNull(message = "Campo obrigatório!")
    @Min(value = 1, message = "A ordem deve ser maior ou igual a 1")
    private Integer ordem;

    public Categoria() {
    }

    public Categoria(String nome, Natureza natureza) {
        this.nome = nome;
        this.natureza = natureza;
        this.ativo = true;
    }

    public BigDecimal aplicarImpactoFinanceiro(BigDecimal valor) {
        return this.natureza.aplicarImpactoFinanceiro(valor);
    }

    public BigDecimal calcularValorInvestido(BigDecimal valor){
        if(this.natureza == null) return BigDecimal.ZERO;
        return this.natureza.calcularValorInvestido(valor);
    }

    public Movimento getMovimento(){
        return this.natureza.getMovimento();
    }
}
