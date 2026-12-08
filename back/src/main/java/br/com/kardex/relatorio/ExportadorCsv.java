package br.com.kardex.relatorio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * CSV no padrão do Excel em português: separador ";", vírgula decimal e
 * BOM no início (sem ele o Excel não reconhece os acentos do UTF-8).
 * Só cabeçalho e dados, sem título: o arquivo pode ser importado direto.
 */
public final class ExportadorCsv {

    private static final String SEPARADOR = ";";
    private static final String BOM = "﻿";

    private ExportadorCsv() {
    }

    public static byte[] gerar(Tabela tabela) {
        StringBuilder csv = new StringBuilder(BOM);
        csv.append(tabela.colunas().stream()
                .map(coluna -> escapar(coluna.titulo()))
                .collect(Collectors.joining(SEPARADOR))).append("\r\n");
        tabela.linhas().forEach(linha -> csv.append(linha(tabela.colunas(), linha)).append("\r\n"));
        if (tabela.total() != null) {
            csv.append(linha(tabela.colunas(), tabela.total())).append("\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String linha(List<Coluna> colunas, List<Object> valores) {
        return IntStream.range(0, colunas.size())
                .mapToObj(i -> formatar(colunas.get(i), valores.get(i)))
                .collect(Collectors.joining(SEPARADOR));
    }

    private static String formatar(Coluna coluna, Object valor) {
        if (valor == null) {
            return "";
        }
        if (valor instanceof BigDecimal numero) {
            BigDecimal ajustado = switch (coluna.tipo()) {
                case VALOR -> numero.setScale(2, RoundingMode.HALF_EVEN);
                case QUANTIDADE, TEXTO -> numero.stripTrailingZeros();
            };
            // Sem separador de milhar: "1234,50" o Excel lê como número; "1.234,50" às vezes vira texto.
            return ajustado.toPlainString().replace('.', ',');
        }
        return escapar(valor.toString());
    }

    /** Texto com ; aspas ou quebra de linha vai entre aspas, com as aspas internas dobradas. */
    private static String escapar(String texto) {
        if (texto.contains(SEPARADOR) || texto.contains("\"") || texto.contains("\n")) {
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }
}
