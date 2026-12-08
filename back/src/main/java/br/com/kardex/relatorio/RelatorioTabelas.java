package br.com.kardex.relatorio;

import br.com.kardex.controller.response.BalancoProdutoResponse;
import br.com.kardex.controller.response.BalancoResponse;
import br.com.kardex.controller.response.GiroProdutoResponse;
import br.com.kardex.controller.response.GiroResponse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/** Converte cada relatório numa Tabela, que os exportadores sabem desenhar. */
public final class RelatorioTabelas {

    private RelatorioTabelas() {
    }

    public static Tabela giro(GiroResponse giro) {
        List<Coluna> colunas = List.of(
                Coluna.texto("SKU", 1.5f),
                Coluna.texto("Produto", 2.8f),
                Coluna.texto("Un.", 0.5f),
                Coluna.quantidade("Estoque inicial"),
                Coluna.quantidade("Estoque final"),
                Coluna.quantidade("Estoque médio"),
                Coluna.quantidade("Saídas"),
                Coluna.quantidade("Perdas"),
                Coluna.valor("Custo das saídas (R$)"),
                Coluna.valor("Giro"),
                Coluna.quantidade("Cobertura (dias)"));

        List<List<Object>> linhas = giro.produtos().stream()
                .map(RelatorioTabelas::linha)
                .toList();

        List<Object> total = Arrays.asList("Total", "Giro geral (em R$)", null, null, null, null, null, null,
                giro.custoDasSaidas(), giro.giroGeral(), null);

        String nota = "Giro = saídas ÷ estoque médio (quanto maior, mais rápido o produto sai). "
                + "Cobertura = quantos dias o estoque final dura no ritmo de saída do período. "
                + "Giro geral = custo das saídas ÷ estoque médio em R$ (em valor, porque não se somam quilos e unidades). "
                + "Vazio: não se aplica (sem estoque médio ou sem saídas).";

        return new Tabela("Giro de estoque", subtitulo(giro.inicio(), giro.fim(), giro.geradoEm()), colunas,
                linhas, total, nota);
    }

    public static Tabela balanco(BalancoResponse balanco) {
        List<Coluna> colunas = List.of(
                Coluna.texto("SKU", 1.5f),
                Coluna.texto("Produto", 2.8f),
                Coluna.valor("Estoque inicial (R$)"),
                Coluna.valor("Entradas (R$)"),
                Coluna.valor("Saídas (R$)"),
                Coluna.valor("Perdas (R$)"),
                Coluna.valor("Ajustes (R$)"),
                Coluna.valor("Estoque final (R$)"));

        List<List<Object>> linhas = balanco.produtos().stream()
                .map(RelatorioTabelas::linha)
                .toList();

        String nota = "Valores pelo custo de compra de cada lote. Em cada linha: "
                + "estoque inicial + entradas - saídas - perdas + ajustes = estoque final. "
                + "Ajustes positivos: a contagem física achou mais do que o sistema mostrava.";

        return new Tabela("Balanço financeiro do estoque (pelo custo)",
                subtitulo(balanco.inicio(), balanco.fim(), balanco.geradoEm()), colunas, linhas,
                linha(balanco.total()), nota);
    }

    private static List<Object> linha(GiroProdutoResponse produto) {
        return Arrays.asList(produto.sku(), produto.nome(), produto.unidadeMedida().getSigla(),
                produto.estoqueInicial(), produto.estoqueFinal(), produto.estoqueMedio(), produto.saidas(),
                produto.perdas(), produto.custoDasSaidas(), produto.giro(), produto.coberturaDias());
    }

    private static List<Object> linha(BalancoProdutoResponse produto) {
        return Arrays.asList(produto.sku() == null ? produto.nome() : produto.sku(),
                produto.sku() == null ? null : produto.nome(), produto.estoqueInicial(), produto.entradas(),
                produto.saidas(), produto.perdas(), produto.ajustes(), produto.estoqueFinal());
    }

    private static String subtitulo(LocalDate inicio, LocalDate fim, LocalDateTime geradoEm) {
        return "Período: " + Formatos.data(inicio) + " a " + Formatos.data(fim)
                + "  ·  Gerado em " + Formatos.dataHora(geradoEm);
    }
}
