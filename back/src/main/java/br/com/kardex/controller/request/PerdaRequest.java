package br.com.kardex.controller.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Exemplo: { "loteId": 3, "quantidade": 6, "motivo": "Lote vencido" } */
public record PerdaRequest(

        @NotNull(message = "O lote é obrigatório")
        Long loteId,

        @NotNull(message = "A quantidade é obrigatória")
        @Positive(message = "A quantidade deve ser maior que zero")
        @Digits(integer = 12, fraction = 3, message = "A quantidade deve ter no máximo 3 casas decimais")
        BigDecimal quantidade,

        @NotBlank(message = "O motivo é obrigatório")
        @Size(max = 200, message = "O motivo deve ter no máximo 200 caracteres")
        String motivo
) {
}
