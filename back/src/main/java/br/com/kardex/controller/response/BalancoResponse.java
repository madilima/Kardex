package br.com.kardex.controller.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Balanço financeiro do estoque no período: de onde veio e para onde foi o valor do estoque. */
public record BalancoResponse(
        LocalDate inicio,
        LocalDate fim,
        LocalDateTime geradoEm,
        BalancoProdutoResponse total,
        List<BalancoProdutoResponse> produtos
) {
}
