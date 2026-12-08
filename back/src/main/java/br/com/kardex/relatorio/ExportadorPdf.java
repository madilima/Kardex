package br.com.kardex.relatorio;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;

/** PDF em A4 deitado, com título, período e a tabela (OpenPDF). */
public final class ExportadorPdf {

    private static final Color CINZA_CABECALHO = new Color(230, 233, 237);
    private static final Color CINZA_LINHA = new Color(247, 248, 250);
    private static final Color CINZA_TEXTO = new Color(90, 96, 105);

    private static final Font TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
    private static final Font SUBTITULO = FontFactory.getFont(FontFactory.HELVETICA, 9, Font.NORMAL, CINZA_TEXTO);
    private static final Font CABECALHO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);
    private static final Font TEXTO = FontFactory.getFont(FontFactory.HELVETICA, 8);
    private static final Font TOTAL = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);

    private ExportadorPdf() {
    }

    public static byte[] gerar(Tabela tabela) {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4.rotate(), 30, 30, 30, 30);
        PdfWriter.getInstance(documento, saida);
        documento.open();

        documento.add(new Paragraph(tabela.titulo(), TITULO));
        documento.add(new Paragraph(tabela.subtitulo(), SUBTITULO));

        PdfPTable pdf = new PdfPTable(larguras(tabela.colunas()));
        pdf.setWidthPercentage(100);
        pdf.setSpacingBefore(12);
        pdf.setHeaderRows(1); // o cabeçalho se repete em cada página

        for (Coluna coluna : tabela.colunas()) {
            PdfPCell celula = celula(coluna.titulo(), CABECALHO, coluna.isNumerica());
            celula.setBackgroundColor(CINZA_CABECALHO);
            pdf.addCell(celula);
        }

        List<List<Object>> linhas = tabela.linhas();
        for (int i = 0; i < linhas.size(); i++) {
            Color fundo = i % 2 == 1 ? CINZA_LINHA : Color.WHITE; // linhas zebradas
            adicionarLinha(pdf, tabela.colunas(), linhas.get(i), TEXTO, fundo, "—");
        }
        if (tabela.total() != null) {
            adicionarLinha(pdf, tabela.colunas(), tabela.total(), TOTAL, CINZA_CABECALHO, "");
        }
        documento.add(pdf);

        if (tabela.nota() != null) {
            Paragraph nota = new Paragraph(tabela.nota(), SUBTITULO);
            nota.setSpacingBefore(10);
            documento.add(nota);
        }
        documento.close();
        return saida.toByteArray();
    }

    /** Largura relativa de cada coluna: o nome do produto ganha mais espaço que a unidade. */
    private static float[] larguras(List<Coluna> colunas) {
        float[] larguras = new float[colunas.size()];
        for (int i = 0; i < colunas.size(); i++) {
            larguras[i] = colunas.get(i).largura();
        }
        return larguras;
    }

    /** "vazio" é o que aparece no lugar de um valor nulo: "—" nas linhas, nada no total. */
    private static void adicionarLinha(PdfPTable pdf, List<Coluna> colunas, List<Object> valores, Font fonte,
                                       Color fundo, String vazio) {
        for (int i = 0; i < colunas.size(); i++) {
            Coluna coluna = colunas.get(i);
            Object valor = valores.get(i);
            String texto = valor == null ? vazio : formatar(coluna, valor);
            PdfPCell celula = celula(texto, fonte, coluna.isNumerica());
            celula.setBackgroundColor(fundo);
            pdf.addCell(celula);
        }
    }

    private static PdfPCell celula(String texto, Font fonte, boolean alinharADireita) {
        PdfPCell celula = new PdfPCell(new Phrase(texto, fonte));
        celula.setHorizontalAlignment(alinharADireita ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
        celula.setPadding(4);
        celula.setBorder(Rectangle.BOTTOM);
        celula.setBorderColor(CINZA_CABECALHO);
        return celula;
    }

    private static String formatar(Coluna coluna, Object valor) {
        if (valor instanceof BigDecimal numero) {
            return switch (coluna.tipo()) {
                case VALOR -> Formatos.numero(numero, 2, 2);
                case QUANTIDADE, TEXTO -> Formatos.quantidade(numero);
            };
        }
        return valor.toString();
    }
}
