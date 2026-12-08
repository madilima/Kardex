package br.com.kardex.controller.response;

import br.com.kardex.domain.UnidadeMedida;

import java.math.BigDecimal;

/**
 * Giro de um produto no período, em quantidade.
 *
 * @param giro          saídas ÷ estoque médio: quantas vezes o estoque "girou" (nulo sem estoque médio)
 * @param coberturaDias quantos dias o estoque final dura no ritmo de saída do período (nulo sem saídas)
 */
public record GiroProdutoResponse(
        Long produtoId,
        String sku,
        String nome,
        UnidadeMedida unidadeMedida,
        BigDecimal estoqueInicial,
        BigDecimal estoqueFinal,
        BigDecimal estoqueMedio,
        BigDecimal saidas,
        BigDecimal perdas,
        BigDecimal custoDasSaidas,
        BigDecimal giro,
        BigDecimal coberturaDias
) {
}
