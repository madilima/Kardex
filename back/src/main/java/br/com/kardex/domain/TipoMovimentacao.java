package br.com.kardex.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;

/**
 * Tipos de movimentação do histórico. A quantidade gravada é sempre positiva:
 * o sentido (aumenta ou diminui o estoque) vem do tipo.
 */
@Getter
@RequiredArgsConstructor
public enum TipoMovimentacao {

    /** Mercadoria recebida: cria um lote novo. */
    ENTRADA(Sentido.ENTRADA, false),
    /** Venda ou consumo: sai dos lotes na ordem FEFO/FIFO. */
    SAIDA(Sentido.SAIDA, false),
    /** Mercadoria vencida, quebrada ou estragada, de um lote específico. */
    PERDA(Sentido.SAIDA, true),
    /** Contagem física encontrou mais do que o sistema mostrava. */
    AJUSTE_POSITIVO(Sentido.ENTRADA, true),
    /** Contagem física encontrou menos do que o sistema mostrava. */
    AJUSTE_NEGATIVO(Sentido.SAIDA, true);

    private final Sentido sentido;
    private final boolean exigeMotivo;

    /** +10 para quem entra no estoque, -10 para quem sai. */
    public BigDecimal comSinal(BigDecimal quantidade) {
        return sentido == Sentido.ENTRADA ? quantidade : quantidade.negate();
    }
}
