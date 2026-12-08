package br.com.kardex.controller.request;

import br.com.kardex.domain.UnidadeMedida;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Exemplo:
 * { "sku": "LAT-LEITE-1L", "nome": "Leite integral 1 L", "categoriaId": 1, "unidadeMedida": "UN",
 *   "precoCusto": 4.20, "precoVenda": 5.99, "estoqueMinimo": 24, "perecivel": true }
 */
public record ProdutoRequest(

        @NotBlank(message = "O SKU é obrigatório")
        String sku,

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
        String nome,

        @Size(max = 300, message = "A descrição deve ter no máximo 300 caracteres")
        String descricao,

        @NotNull(message = "A categoria é obrigatória")
        Long categoriaId,

        @NotNull(message = "A unidade de medida é obrigatória")
        UnidadeMedida unidadeMedida,

        @NotNull(message = "O preço de custo é obrigatório")
        @PositiveOrZero(message = "O preço de custo não pode ser negativo")
        @Digits(integer = 10, fraction = 2, message = "O preço de custo deve ter no máximo 2 casas decimais")
        BigDecimal precoCusto,

        @NotNull(message = "O preço de venda é obrigatório")
        @PositiveOrZero(message = "O preço de venda não pode ser negativo")
        @Digits(integer = 10, fraction = 2, message = "O preço de venda deve ter no máximo 2 casas decimais")
        BigDecimal precoVenda,

        @NotNull(message = "O estoque mínimo é obrigatório")
        @PositiveOrZero(message = "O estoque mínimo não pode ser negativo")
        @Digits(integer = 12, fraction = 3, message = "O estoque mínimo deve ter no máximo 3 casas decimais")
        BigDecimal estoqueMinimo,

        @NotNull(message = "Informe se o produto é perecível")
        Boolean perecivel
) {
}
