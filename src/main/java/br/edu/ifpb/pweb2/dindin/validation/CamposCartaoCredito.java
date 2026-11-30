package br.edu.ifpb.pweb2.dindin.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Validação cruzada (envolve mais de um campo), por isso vai na CLASSE e não num campo:
 * se o tipo da conta for CREDITO, limiteCredito e diaFechamento passam a ser obrigatórios.
 */
@Documented
@Constraint(validatedBy = CamposCartaoCreditoValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface CamposCartaoCredito {

    String message() default "Campo obrigatório para cartão de crédito!";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
