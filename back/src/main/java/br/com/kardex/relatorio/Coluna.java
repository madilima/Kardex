package br.com.kardex.relatorio;

/**
 * Uma coluna de relatório. O tipo diz como cada exportador formata o valor;
 * a largura é relativa às outras colunas (usada no PDF).
 */
public record Coluna(String titulo, Tipo tipo, float largura) {

    public enum Tipo {
        /** Texto, alinhado à esquerda. */
        TEXTO,
        /** Até 3 casas decimais: 12 · 2,5 */
        QUANTIDADE,
        /** Sempre 2 casas decimais: 1.234,50 */
        VALOR
    }

    public static Coluna texto(String titulo, float largura) {
        return new Coluna(titulo, Tipo.TEXTO, largura);
    }

    public static Coluna quantidade(String titulo) {
        return new Coluna(titulo, Tipo.QUANTIDADE, 1);
    }

    public static Coluna valor(String titulo) {
        return new Coluna(titulo, Tipo.VALOR, 1.2f);
    }

    public boolean isNumerica() {
        return tipo != Tipo.TEXTO;
    }
}
