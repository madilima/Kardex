package br.com.kardex.controller.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Relatório de giro de estoque. Por produto, o giro é em quantidade; o giro
 * geral é em valor (R$), porque não dá para somar quilos com unidades.
 *
 * @param custoDasSaidas    custo da mercadoria que saiu (CMV)
 * @param estoqueMedioValor (valor do estoque no início + no fim) ÷ 2, pelo custo
 * @param giroGeral         custoDasSaidas ÷ estoqueMedioValor (nulo sem estoque)
 */
public record GiroResponse(
        LocalDate inicio,
        LocalDate fim,
        long dias,
        LocalDateTime geradoEm,
        BigDecimal custoDasSaidas,
        BigDecimal estoqueMedioValor,
        BigDecimal giroGeral,
        List<GiroProdutoResponse> produtos
) {
}
