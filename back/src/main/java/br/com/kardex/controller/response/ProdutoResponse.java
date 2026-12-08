package br.com.kardex.controller.response;

import br.com.kardex.domain.UnidadeMedida;

import java.math.BigDecimal;

public record ProdutoResponse(
        Long id,
        String sku,
        String nome,
        String descricao,
        Long categoriaId,
        String categoriaNome,
        UnidadeMedida unidadeMedida,
        BigDecimal precoCusto,
        BigDecimal precoVenda,
        BigDecimal estoqueMinimo,
        BigDecimal estoqueAtual,
        boolean perecivel,
        boolean ativo,
        boolean abaixoDoMinimo
) {
}
