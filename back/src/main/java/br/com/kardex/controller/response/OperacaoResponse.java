package br.com.kardex.controller.response;

import br.com.kardex.domain.TipoMovimentacao;

import java.math.BigDecimal;
import java.util.List;

/**
 * Resultado de uma entrada, saída, perda ou ajuste. Uma saída que passou por
 * dois lotes traz duas movimentações, com o mesmo código de operação.
 */
public record OperacaoResponse(
        String codigoOperacao,
        TipoMovimentacao tipo,
        Long produtoId,
        String sku,
        BigDecimal quantidade,
        BigDecimal estoqueAtual,
        List<MovimentacaoResponse> movimentacoes
) {
}
