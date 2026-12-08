package br.com.kardex.controller.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Exemplo: { "produtoId": 1, "codigoLote": "LT2612C", "validade": "2026-12-31", "quantidade": 60,
 *            "custoUnitario": 4.30, "observacao": "NF 1234" }
 * Sem custo unitário, vale o preço de custo do produto. Validade só para perecíveis.
 */
public record EntradaRequest(

        @NotNull(message = "O produto é obrigatório")
        Long produtoId,

        @NotBlank(message = "O código do lote é obrigatório")
        @Size(max = 40, message = "O código do lote deve ter no máximo 40 caracteres")
        String codigoLote,

        LocalDate validade,

        @NotNull(message = "A quantidade é obrigatória")
        @Positive(message = "A quantidade deve ser maior que zero")
        @Digits(integer = 12, fraction = 3, message = "A quantidade deve ter no máximo 3 casas decimais")
        BigDecimal quantidade,

        @PositiveOrZero(message = "O custo unitário não pode ser negativo")
        @Digits(integer = 10, fraction = 2, message = "O custo unitário deve ter no máximo 2 casas decimais")
        BigDecimal custoUnitario,

        @Size(max = 200, message = "A observação deve ter no máximo 200 caracteres")
        String observacao
) {
}
