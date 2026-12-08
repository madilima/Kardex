package br.com.kardex.controller.response;

import br.com.kardex.domain.TipoMovimentacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovimentacaoResponse(
        Long id,
        String codigoOperacao,
        LocalDateTime dataHora,
        TipoMovimentacao tipo,
        Long produtoId,
        String sku,
        String produtoNome,
        Long loteId,
        String lote,
        BigDecimal quantidade,
        BigDecimal saldoLoteApos,
        BigDecimal estoqueProdutoApos,
        BigDecimal custoUnitario,
        String motivo,
        String usuario
) {
}
