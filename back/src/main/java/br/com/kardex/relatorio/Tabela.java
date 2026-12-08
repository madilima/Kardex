package br.com.kardex.relatorio;

import java.util.List;

/**
 * Um relatório pronto para exportar, independente do formato: título, colunas,
 * linhas, uma linha de total e uma nota explicativa. Cada relatório vira uma
 * Tabela (RelatorioTabelas) e cada formato sabe desenhar qualquer Tabela
 * (ExportadorCsv, ExportadorPdf). Um relatório novo não precisa mexer nos exportadores.
 *
 * Os valores ficam crus (String, BigDecimal ou null): a formatação é de cada exportador.
 */
public record Tabela(String titulo, String subtitulo, List<Coluna> colunas, List<List<Object>> linhas,
                     List<Object> total, String nota) {
}
