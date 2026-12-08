package br.com.kardex.controller.response;

import java.math.BigDecimal;
import java.util.List;

/**
 * O produto e os lotes com saldo, já na ordem em que vão sair (FEFO/FIFO):
 * o primeiro da lista é o próximo a sair.
 *
 * @param estoqueDisponivel o que pode sair numa venda (sem os lotes vencidos)
 * @param valorEmEstoque    soma de saldo × custo de cada lote
 */
public record ProdutoDetalheResponse(
        ProdutoResponse produto,
        BigDecimal estoqueDisponivel,
        BigDecimal estoqueVencido,
        BigDecimal valorEmEstoque,
        List<LoteResponse> lotesNaOrdemDeSaida
) {
}
