package br.com.kardex.relatorio;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExportadoresTest {

    private final Tabela tabela = new Tabela("Teste", "Período: 01/11/2026 a 30/11/2026",
            List.of(Coluna.texto("Produto", 2), Coluna.quantidade("Saídas"), Coluna.valor("Custo (R$)")),
            List.of(
                    Arrays.asList("Queijo; muçarela", new BigDecimal("1.250"), new BigDecimal("39.375")),
                    Arrays.asList("Leite \"integral\"", new BigDecimal("1234"), null)),
            Arrays.asList("Total", null, new BigDecimal("1234.5")),
            "Nota de rodapé: só aparece no PDF.");

    @Test
    void csvNoPadraoDoExcelEmPortugues() {
        String csv = new String(ExportadorCsv.gerar(tabela), StandardCharsets.UTF_8);

        assertThat(csv).startsWith("﻿"); // BOM: o Excel reconhece o UTF-8
        assertThat(csv.substring(1).split("\r\n")).containsExactly(
                "Produto;Saídas;Custo (R$)",
                "\"Queijo; muçarela\";1,25;39,38",   // texto com ; vai entre aspas; vírgula decimal
                "\"Leite \"\"integral\"\"\";1234;",  // aspas dobradas; nulo vira vazio
                "Total;;1234,50");
    }

    @Test
    void pdfValido() {
        byte[] pdf = ExportadorPdf.gerar(tabela);

        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        assertThat(pdf.length).isGreaterThan(1000);
    }
}
