package br.com.kardex.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Monta objetos de domínio para os testes, sem banco. "Hoje" é 07/12/2026. */
public final class Fabrica {

    public static final LocalDate HOJE = LocalDate.of(2026, 12, 7);

    private Fabrica() {
    }

    public static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }

    public static Categoria categoria() {
        return new Categoria("Laticínios", null);
    }

    public static Produto perecivel(UnidadeMedida unidade) {
        return new Produto("LAT-LEITE-1L", "Leite integral 1 L", null, categoria(), unidade, bd("4.00"),
                bd("6.00"), bd("10"), true, HOJE.minusDays(90).atStartOfDay());
    }

    public static Produto perecivel() {
        return perecivel(UnidadeMedida.UN);
    }

    public static Produto naoPerecivel() {
        return new Produto("LIM-DET-500", "Detergente 500 ml", null, categoria(), UnidadeMedida.UN, bd("2.00"),
                bd("3.50"), bd("5"), false, HOJE.minusDays(90).atStartOfDay());
    }

    /** Operação feita "dia" dias depois de hoje (negativo = no passado), às 10h. */
    public static Responsavel em(int dia) {
        return new Responsavel("operador", HOJE.plusDays(dia).atTime(10, 0));
    }

    public static Responsavel hoje() {
        return em(0);
    }

    /** Dá entrada num lote no dia indicado. Validade em dias a partir de hoje (null = sem validade). */
    public static Lote lote(Produto produto, String codigo, Integer validadeEmDias, String quantidade, int diaEntrada) {
        LocalDate validade = validadeEmDias == null ? null : HOJE.plusDays(validadeEmDias);
        return produto.darEntrada(codigo, validade, bd(quantidade), null, null, em(diaEntrada)).lote();
    }
}
