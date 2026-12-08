package br.com.kardex.controller.response;

import java.math.BigDecimal;

/**
 * Valores em R$, pelo custo dos lotes. Sempre fecha:
 * estoqueInicial + entradas - saidas - perdas + ajustes = estoqueFinal
 * (ajustes é o saldo dos ajustes: positivo se a contagem achou mais do que o sistema tinha).
 */
public record BalancoProdutoResponse(
        Long produtoId,
        String sku,
        String nome,
        BigDecimal estoqueInicial,
        BigDecimal entradas,
        BigDecimal saidas,
        BigDecimal perdas,
        BigDecimal ajustes,
        BigDecimal estoqueFinal
) {
}
