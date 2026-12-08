package br.com.kardex.controller.response;

import br.com.kardex.domain.UnidadeMedida;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Lote vencido ou perto de vencer. "valorEmRisco" é saldo × custo. */
public record LoteAlertaResponse(
        Long loteId,
        Long produtoId,
        String sku,
        String produtoNome,
        String lote,
        LocalDate validade,
        long diasParaVencer,
        BigDecimal saldo,
        UnidadeMedida unidadeMedida,
        BigDecimal valorEmRisco
) {
}
