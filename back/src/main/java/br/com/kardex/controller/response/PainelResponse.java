package br.com.kardex.controller.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Números do painel (tela inicial do front), numa chamada só.
 *
 * @param valorEmEstoque soma de saldo × custo de todos os lotes com saldo
 * @param dias           um item por dia dos últimos 30 dias (hoje inclusive), dias sem movimento com zero
 */
public record PainelResponse(
        LocalDateTime geradoEm,
        long produtosAtivos,
        int produtosAbaixoDoMinimo,
        BigDecimal valorEmEstoque,
        int lotesVencendo,
        int lotesVencidos,
        List<MovimentoDoDiaResponse> dias
) {
}
