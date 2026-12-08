package br.com.kardex.relatorio;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatos brasileiros usados nos relatórios e nos e-mails: 1.234,56 · 07/12/2026. */
public final class Formatos {

    private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Formatos() {
    }

    /** R$ 1.234,56 */
    public static String dinheiro(BigDecimal valor) {
        return "R$ " + numero(valor, 2, 2);
    }

    /** 1.234,5 (até 3 casas, sem zeros sobrando) */
    public static String quantidade(BigDecimal valor) {
        return numero(valor, 0, 3);
    }

    /** Número com separador de milhar e vírgula decimal. */
    public static String numero(BigDecimal valor, int minimoDeCasas, int maximoDeCasas) {
        DecimalFormat formato = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(BRASIL));
        formato.setMinimumFractionDigits(minimoDeCasas);
        formato.setMaximumFractionDigits(maximoDeCasas);
        return formato.format(valor);
    }

    public static String data(LocalDate data) {
        return data.format(DATA);
    }

    public static String dataHora(LocalDateTime dataHora) {
        return dataHora.format(DATA_HORA);
    }
}
