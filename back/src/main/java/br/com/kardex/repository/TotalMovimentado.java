package br.com.kardex.repository;

import br.com.kardex.domain.TipoMovimentacao;

import java.math.BigDecimal;

/**
 * Uma linha do GROUP BY produto + tipo das movimentações, usado nos relatórios.
 * Ex.: produto 3, SAIDA, 42 un, R$ 176,40 de custo.
 */
public record TotalMovimentado(Long produtoId, TipoMovimentacao tipo, BigDecimal quantidade, BigDecimal valorCusto) {

    /** Positiva para entradas, negativa para saídas. */
    public BigDecimal quantidadeComSinal() {
        return tipo.comSinal(quantidade);
    }

    public BigDecimal valorComSinal() {
        return tipo.comSinal(valorCusto);
    }
}
