package br.com.kardex.domain;

/** Resultado de uma entrada: o lote criado e a movimentação que registra a entrada dele. */
public record Entrada(Lote lote, Movimentacao movimentacao) {
}
