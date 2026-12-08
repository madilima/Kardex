package br.com.kardex.controller.response;

import br.com.kardex.domain.UnidadeMedida;

import java.math.BigDecimal;

/** Produto abaixo do estoque mínimo. "faltam" é quanto falta para chegar ao mínimo. */
public record EstoqueBaixoResponse(
        Long produtoId,
        String sku,
        String nome,
        UnidadeMedida unidadeMedida,
        BigDecimal estoqueAtual,
        BigDecimal estoqueMinimo,
        BigDecimal faltam
) {
}
