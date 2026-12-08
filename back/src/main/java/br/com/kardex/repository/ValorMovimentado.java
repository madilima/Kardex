package br.com.kardex.repository;

import br.com.kardex.domain.TipoMovimentacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Uma movimentação resumida a quando, tipo e valor (quantidade × custo), para o gráfico do painel. */
public record ValorMovimentado(LocalDateTime dataHora, TipoMovimentacao tipo, BigDecimal valor) {
}
