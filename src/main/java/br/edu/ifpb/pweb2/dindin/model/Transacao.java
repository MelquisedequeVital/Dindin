package br.edu.ifpb.pweb2.dindin.model;

import br.edu.ifpb.pweb2.dindin.model.enums.Movimento;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

@Entity
@Data
public class Transacao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Campo obrigatório!")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate data;

    @NotBlank(message = "Campo obrigatório!")
    @Size(max = 100, message = "A descrição deve ter no máximo 100 caracteres")
    private String descricao;

    @NotNull(message = "Campo obrigatório!")
    @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
    @Digits(integer = 10, fraction = 2, message = "Informe um valor com até 2 casas decimais")
    private BigDecimal valor;

    @ManyToOne
    @JoinColumn(name = "conta_id")
    private Conta conta;

    @ManyToOne
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @OneToMany(mappedBy = "transacao", cascade = CascadeType.ALL, orphanRemoval = true)
    @Valid // validação em cadeia: valida também cada Comentario da lista (tamanho do texto)
    private List<Comentario> comentarios = new ArrayList<>();

    public Transacao() {
    }

    public Transacao(LocalDate data, String descricao, BigDecimal valor, Conta conta,
            Categoria categoria) {
        this.data = data;
        this.descricao = descricao;
        this.valor = valor;

        this.conta = conta;
        this.categoria = categoria;
    }

    public void addComentario(Comentario comentario){
        this.comentarios.add(comentario);
        comentario.setTransacao(this);
    }

    public BigDecimal getImpactoFinanceiro() {
        if (this.categoria == null || this.valor == null) {
            return BigDecimal.ZERO;
        }

        return this.categoria.aplicarImpactoFinanceiro(valor);
    }

    public BigDecimal getValorInvestido(){
        if(this.categoria == null) return BigDecimal.ZERO;
        return this.categoria.calcularValorInvestido(valor);
    }

    public Movimento getMovimento(){
        return this.categoria.getMovimento();
    }

}
