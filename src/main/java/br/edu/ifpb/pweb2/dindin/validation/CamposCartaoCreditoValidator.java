package br.edu.ifpb.pweb2.dindin.validation;

import br.edu.ifpb.pweb2.dindin.model.dtos.ContaForm;
import br.edu.ifpb.pweb2.dindin.model.enums.TipoConta;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CamposCartaoCreditoValidator implements ConstraintValidator<CamposCartaoCredito, ContaForm> {

    @Override
    public boolean isValid(ContaForm form, ConstraintValidatorContext context) {
        if (form == null || form.getTipoConta() != TipoConta.CREDITO) {
            return true; // conta corrente não precisa de limite nem de fechamento
        }

        boolean valido = true;

        /*
         * Por padrão o erro de uma validação de classe é "global" (não fica preso a campo nenhum).
         * Desligamos a mensagem padrão e criamos uma presa ao campo certo (addPropertyNode),
         * assim o th:errors="*{limiteCredito}" consegue mostrá-la embaixo do input.
         */
        context.disableDefaultConstraintViolation();

        if (form.getLimiteCredito() == null) {
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("limiteCredito")
                    .addConstraintViolation();
            valido = false;
        }

        if (form.getDiaFechamento() == null) {
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("diaFechamento")
                    .addConstraintViolation();
            valido = false;
        }

        return valido;
    }
}
