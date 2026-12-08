package br.com.kardex.controller;

import br.com.kardex.controller.response.BalancoResponse;
import br.com.kardex.controller.response.GiroResponse;
import br.com.kardex.relatorio.ExportadorCsv;
import br.com.kardex.relatorio.ExportadorPdf;
import br.com.kardex.relatorio.RelatorioTabelas;
import br.com.kardex.relatorio.Tabela;
import br.com.kardex.service.RelatorioService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/**
 * Cada relatório em três formatos: JSON (para telas e integrações), CSV
 * (planilha) e PDF (impressão). Sem datas, os últimos 30 dias.
 *   GET /relatorios/giro?inicio=2026-11-01&fim=2026-11-30
 *   GET /relatorios/giro/csv?...   GET /relatorios/giro/pdf?...
 */
@RestController
@RequestMapping("/relatorios")
@RequiredArgsConstructor
public class RelatorioController {

    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final RelatorioService relatorioService;

    @GetMapping("/giro")
    public GiroResponse giro(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return relatorioService.giro(inicio, fim);
    }

    @GetMapping("/giro/csv")
    public ResponseEntity<byte[]> giroCsv(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        GiroResponse giro = relatorioService.giro(inicio, fim);
        return csv(RelatorioTabelas.giro(giro), nome("giro-de-estoque", giro.inicio(), giro.fim()));
    }

    @GetMapping("/giro/pdf")
    public ResponseEntity<byte[]> giroPdf(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        GiroResponse giro = relatorioService.giro(inicio, fim);
        return pdf(RelatorioTabelas.giro(giro), nome("giro-de-estoque", giro.inicio(), giro.fim()));
    }

    @GetMapping("/balanco")
    public BalancoResponse balanco(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return relatorioService.balanco(inicio, fim);
    }

    @GetMapping("/balanco/csv")
    public ResponseEntity<byte[]> balancoCsv(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        BalancoResponse balanco = relatorioService.balanco(inicio, fim);
        return csv(RelatorioTabelas.balanco(balanco), nome("balanco-do-estoque", balanco.inicio(), balanco.fim()));
    }

    @GetMapping("/balanco/pdf")
    public ResponseEntity<byte[]> balancoPdf(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        BalancoResponse balanco = relatorioService.balanco(inicio, fim);
        return pdf(RelatorioTabelas.balanco(balanco), nome("balanco-do-estoque", balanco.inicio(), balanco.fim()));
    }

    private static ResponseEntity<byte[]> csv(Tabela tabela, String nome) {
        return arquivo(ExportadorCsv.gerar(tabela), nome + ".csv", CSV);
    }

    private static ResponseEntity<byte[]> pdf(Tabela tabela, String nome) {
        return arquivo(ExportadorPdf.gerar(tabela), nome + ".pdf", MediaType.APPLICATION_PDF);
    }

    /** "attachment": o navegador baixa o arquivo com esse nome em vez de abrir. */
    private static ResponseEntity<byte[]> arquivo(byte[] conteudo, String nomeDoArquivo, MediaType tipo) {
        return ResponseEntity.ok()
                .contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(nomeDoArquivo).build().toString())
                .body(conteudo);
    }

    /** giro-de-estoque_2026-11-01_a_2026-11-30 */
    private static String nome(String relatorio, LocalDate inicio, LocalDate fim) {
        return relatorio + "_" + inicio + "_a_" + fim;
    }
}
