package br.com.kardex.controller.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Exemplo: { "produtoId": 1, "quantidade": 12, "observacao": "Venda balcão" }
 * Não se escolhe o lote: o sistema retira na ordem FEFO/FIFO.
 */
public record SaidaRequest(

        @NotNull(message = "O produto é obrigatório")
        Long produtoId,

        @NotNull(message = "A quantidade é obrigatória")
        @Positive(message = "A quantidade deve ser maior que zero")
        @Digits(integer = 12, fraction = 3, message = "A quantidade deve ter no máximo 3 casas decimais")
        BigDecimal quantidade,

        @Size(max = 200, message = "A observação deve ter no máximo 200 caracteres")
        String observacao
) {
}
