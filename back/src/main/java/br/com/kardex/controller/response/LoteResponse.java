package br.com.kardex.controller.response;

import br.com.kardex.domain.SituacaoValidade;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record LoteResponse(
        Long id,
        String codigo,
        LocalDate validade,
        SituacaoValidade situacao,
        Long diasParaVencer,
        LocalDateTime dataEntrada,
        BigDecimal quantidadeInicial,
        BigDecimal saldo,
        BigDecimal custoUnitario,
        BigDecimal valorEmEstoque
) {
}
