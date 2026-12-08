package br.com.kardex.controller.response;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Quanto entrou, saiu e se perdeu num dia, em R$ pelo custo dos lotes. */
public record MovimentoDoDiaResponse(LocalDate data, BigDecimal entradas, BigDecimal saidas, BigDecimal perdas) {
}
