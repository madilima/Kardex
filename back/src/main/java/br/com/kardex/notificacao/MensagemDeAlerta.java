package br.com.kardex.notificacao;

import br.com.kardex.controller.response.AlertasResponse;
import br.com.kardex.controller.response.EstoqueBaixoResponse;
import br.com.kardex.controller.response.LoteAlertaResponse;
import br.com.kardex.relatorio.Formatos;

import java.math.BigDecimal;
import java.util.List;

/** Monta o texto dos alertas, igual para todos os notificadores. */
public final class MensagemDeAlerta {

    private MensagemDeAlerta() {
    }

    /** [Kardex] 2 abaixo do mínimo, 3 vencendo, 1 vencido */
    public static String assunto(AlertasResponse alertas) {
        return "[Kardex] %d abaixo do mínimo, %d vencendo, %d vencido(s)".formatted(
                alertas.estoqueBaixo().size(), alertas.vencendo().size(), alertas.vencidos().size());
    }

    public static String texto(AlertasResponse alertas) {
        StringBuilder texto = new StringBuilder();
        texto.append("Alertas do estoque em ").append(Formatos.dataHora(alertas.geradoEm())).append("\n");

        secao(texto, "ABAIXO DO ESTOQUE MÍNIMO", alertas.estoqueBaixo().stream()
                .map(MensagemDeAlerta::linha)
                .toList());
        secao(texto, "VENCEM EM ATÉ " + alertas.diasAntecedencia() + " DIAS", alertas.vencendo().stream()
                .map(lote -> linha(lote, "vence em " + Formatos.data(lote.validade())
                        + " (" + dias(lote.diasParaVencer()) + ")"))
                .toList());
        secao(texto, "VENCIDOS COM SALDO: REGISTRE A PERDA", alertas.vencidos().stream()
                .map(lote -> linha(lote, "venceu em " + Formatos.data(lote.validade())))
                .toList());
        return texto.toString();
    }

    private static void secao(StringBuilder texto, String titulo, List<String> linhas) {
        if (linhas.isEmpty()) {
            return;
        }
        texto.append("\n").append(titulo).append(" (").append(linhas.size()).append(")\n");
        linhas.forEach(linha -> texto.append("- ").append(linha).append("\n"));
    }

    private static String linha(EstoqueBaixoResponse produto) {
        return "%s %s: %s (mínimo %s, faltam %s)".formatted(produto.sku(), produto.nome(),
                quantidade(produto.estoqueAtual(), produto), quantidade(produto.estoqueMinimo(), produto),
                quantidade(produto.faltam(), produto));
    }

    private static String linha(LoteAlertaResponse lote, String quando) {
        return "%s %s, lote %s: %s %s %s — %s".formatted(lote.sku(), lote.produtoNome(), lote.lote(),
                Formatos.quantidade(lote.saldo()), lote.unidadeMedida().getSigla(), quando,
                Formatos.dinheiro(lote.valorEmRisco()));
    }

    private static String quantidade(BigDecimal valor, EstoqueBaixoResponse produto) {
        return Formatos.quantidade(valor) + " " + produto.unidadeMedida().getSigla();
    }

    private static String dias(long dias) {
        if (dias == 0) {
            return "hoje é o último dia";
        }
        return dias == 1 ? "falta 1 dia" : "faltam " + dias + " dias";
    }
}
