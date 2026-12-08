package br.com.kardex.controller.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Exemplo: { "loteId": 7, "contagem": 5, "motivo": "Inventário de dezembro" }
 * "contagem" é quanto existe de fato na prateleira; o sistema calcula a diferença.
 */
public record AjusteRequest(

        @NotNull(message = "O lote é obrigatório")
        Long loteId,

        @NotNull(message = "A contagem é obrigatória")
        @PositiveOrZero(message = "A contagem não pode ser negativa")
        @Digits(integer = 12, fraction = 3, message = "A contagem deve ter no máximo 3 casas decimais")
        BigDecimal contagem,

        @NotBlank(message = "O motivo é obrigatório")
        @Size(max = 200, message = "O motivo deve ter no máximo 200 caracteres")
        String motivo
) {
}
