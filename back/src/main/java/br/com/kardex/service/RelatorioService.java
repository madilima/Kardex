package br.com.kardex.service;

import br.com.kardex.controller.response.BalancoProdutoResponse;
import br.com.kardex.controller.response.BalancoResponse;
import br.com.kardex.controller.response.GiroProdutoResponse;
import br.com.kardex.controller.response.GiroResponse;
import br.com.kardex.domain.Produto;
import br.com.kardex.domain.TipoMovimentacao;
import br.com.kardex.repository.MovimentacaoRepository;
import br.com.kardex.repository.ProdutoRepository;
import br.com.kardex.repository.TotalMovimentado;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Collator;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Relatórios calculados só a partir do histórico de movimentações. Como toda
 * mudança de estoque gera uma movimentação, o estoque em qualquer data passada
 * é a soma (com sinal) de tudo o que aconteceu antes dela.
 *
 * São duas consultas com GROUP BY produto + tipo: o que aconteceu antes do
 * período (dá o estoque inicial) e o que aconteceu dentro dele.
 */
@Service
@RequiredArgsConstructor
public class RelatorioService {

    // Ordem alfabética do português: "Água" vem antes de "Arroz" (a comparação de String poria no fim).
    private static final Collator ORDEM_ALFABETICA = Collator.getInstance(Locale.forLanguageTag("pt-BR"));

    private final MovimentacaoRepository movimentacaoRepository;
    private final ProdutoRepository produtoRepository;
    private final Clock clock;

    /**
     * Giro = saídas ÷ estoque médio. Um giro 4 no mês quer dizer que o estoque
     * médio "se renovou" 4 vezes. Cobertura = quantos dias o estoque final dura
     * no ritmo de saída do período.
     */
    @Transactional(readOnly = true)
    public GiroResponse giro(LocalDate inicio, LocalDate fim) {
        Periodo periodo = Periodo.de(inicio, fim, LocalDate.now(clock));
        List<Resumo> resumos = resumir(periodo);

        List<GiroProdutoResponse> produtos = new ArrayList<>();
        BigDecimal custoDasSaidas = BigDecimal.ZERO;
        BigDecimal valorInicial = BigDecimal.ZERO;
        BigDecimal valorFinal = BigDecimal.ZERO;

        for (Resumo resumo : resumos) {
            Produto produto = resumo.produto();
            BigDecimal estoqueMedio = media(resumo.quantidadeInicial(), resumo.quantidadeFinal(), 3);
            BigDecimal saidas = resumo.quantidade(TipoMovimentacao.SAIDA);
            BigDecimal custo = dinheiro(resumo.valor(TipoMovimentacao.SAIDA));

            produtos.add(new GiroProdutoResponse(produto.getId(), produto.getSku(), produto.getNome(),
                    produto.getUnidadeMedida(), resumo.quantidadeInicial(), resumo.quantidadeFinal(), estoqueMedio,
                    saidas, resumo.quantidade(TipoMovimentacao.PERDA), custo,
                    dividir(saidas, estoqueMedio, 2),
                    dividir(resumo.quantidadeFinal().multiply(BigDecimal.valueOf(periodo.dias())), saidas, 1)));

            custoDasSaidas = custoDasSaidas.add(custo);
            valorInicial = valorInicial.add(resumo.valorInicial());
            valorFinal = valorFinal.add(resumo.valorFinal());
        }

        BigDecimal estoqueMedioValor = media(valorInicial, valorFinal, 2);
        return new GiroResponse(periodo.inicio(), periodo.fim(), periodo.dias(), LocalDateTime.now(clock),
                custoDasSaidas, estoqueMedioValor, dividir(custoDasSaidas, estoqueMedioValor, 2), produtos);
    }

    /**
     * Balanço em R$, pelo custo dos lotes. Por produto e no total, sempre fecha:
     * estoque inicial + entradas - saídas - perdas + ajustes = estoque final.
     */
    @Transactional(readOnly = true)
    public BalancoResponse balanco(LocalDate inicio, LocalDate fim) {
        Periodo periodo = Periodo.de(inicio, fim, LocalDate.now(clock));

        List<BalancoProdutoResponse> produtos = resumir(periodo).stream()
                .map(resumo -> balanco(resumo.produto().getId(), resumo.produto().getSku(),
                        resumo.produto().getNome(),
                        dinheiro(resumo.valorInicial()),
                        dinheiro(resumo.valor(TipoMovimentacao.ENTRADA)),
                        dinheiro(resumo.valor(TipoMovimentacao.SAIDA)),
                        dinheiro(resumo.valor(TipoMovimentacao.PERDA)),
                        dinheiro(resumo.valor(TipoMovimentacao.AJUSTE_POSITIVO)
                                .subtract(resumo.valor(TipoMovimentacao.AJUSTE_NEGATIVO)))))
                .toList();

        BalancoProdutoResponse total = balanco(null, null, "Total",
                somar(produtos, BalancoProdutoResponse::estoqueInicial),
                somar(produtos, BalancoProdutoResponse::entradas),
                somar(produtos, BalancoProdutoResponse::saidas),
                somar(produtos, BalancoProdutoResponse::perdas),
                somar(produtos, BalancoProdutoResponse::ajustes));

        return new BalancoResponse(periodo.inicio(), periodo.fim(), LocalDateTime.now(clock), total, produtos);
    }

    /**
     * O estoque final é calculado a partir das parcelas já arredondadas, para a
     * conta do balanço fechar no centavo.
     */
    private static BalancoProdutoResponse balanco(Long produtoId, String sku, String nome, BigDecimal inicial,
                                                  BigDecimal entradas, BigDecimal saidas, BigDecimal perdas,
                                                  BigDecimal ajustes) {
        BigDecimal estoqueFinal = inicial.add(entradas).subtract(saidas).subtract(perdas).add(ajustes);
        return new BalancoProdutoResponse(produtoId, sku, nome, inicial, entradas, saidas, perdas, ajustes,
                estoqueFinal);
    }

    // ------------------------------------------------------------------

    /**
     * Junta as duas consultas por produto. Fica de fora quem não tinha estoque
     * no começo nem se movimentou no período.
     */
    private List<Resumo> resumir(Periodo periodo) {
        Map<Long, List<TotalMovimentado>> antes = porProduto(
                movimentacaoRepository.totaisAntesDe(periodo.comeco()));
        Map<Long, List<TotalMovimentado>> durante = porProduto(
                movimentacaoRepository.totaisEntre(periodo.comeco(), periodo.fimExclusivo()));

        Set<Long> ids = new HashSet<>(antes.keySet());
        ids.addAll(durante.keySet());

        return produtoRepository.findAllById(ids).stream()
                .map(produto -> Resumo.de(produto, antes.getOrDefault(produto.getId(), List.of()),
                        durante.getOrDefault(produto.getId(), List.of())))
                .filter(resumo -> resumo.quantidadeInicial().signum() != 0 || !resumo.periodo().isEmpty())
                .sorted(Comparator.comparing(resumo -> resumo.produto().getNome(), ORDEM_ALFABETICA))
                .toList();
    }

    private static Map<Long, List<TotalMovimentado>> porProduto(List<TotalMovimentado> totais) {
        return totais.stream().collect(Collectors.groupingBy(TotalMovimentado::produtoId));
    }

    private static BigDecimal media(BigDecimal a, BigDecimal b, int casas) {
        return a.add(b).divide(BigDecimal.valueOf(2), casas, RoundingMode.HALF_EVEN);
    }

    /** Nulo quando o divisor é zero (ex.: giro de um produto sem estoque médio). */
    private static BigDecimal dividir(BigDecimal dividendo, BigDecimal divisor, int casas) {
        return divisor.signum() == 0 ? null : dividendo.divide(divisor, casas, RoundingMode.HALF_EVEN);
    }

    private static BigDecimal dinheiro(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_EVEN);
    }

    private static BigDecimal somar(List<BalancoProdutoResponse> linhas,
                                    Function<BalancoProdutoResponse, BigDecimal> campo) {
        return linhas.stream().map(campo).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    /**
     * O que aconteceu com um produto: o estoque no começo do período (quantidade
     * e valor) e as somas do período por tipo de movimentação.
     */
    record Resumo(Produto produto, BigDecimal quantidadeInicial, BigDecimal valorInicial,
                  Map<TipoMovimentacao, TotalMovimentado> periodo) {

        static Resumo de(Produto produto, List<TotalMovimentado> antes, List<TotalMovimentado> durante) {
            BigDecimal quantidade = antes.stream().map(TotalMovimentado::quantidadeComSinal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal valor = antes.stream().map(TotalMovimentado::valorComSinal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<TipoMovimentacao, TotalMovimentado> porTipo = new EnumMap<>(TipoMovimentacao.class);
            durante.forEach(total -> porTipo.put(total.tipo(), total));
            return new Resumo(produto, quantidade, valor, porTipo);
        }

        BigDecimal quantidade(TipoMovimentacao tipo) {
            TotalMovimentado total = periodo.get(tipo);
            return total == null ? BigDecimal.ZERO : total.quantidade();
        }

        BigDecimal valor(TipoMovimentacao tipo) {
            TotalMovimentado total = periodo.get(tipo);
            return total == null ? BigDecimal.ZERO : total.valorCusto();
        }

        BigDecimal quantidadeFinal() {
            return periodo.values().stream().map(TotalMovimentado::quantidadeComSinal)
                    .reduce(quantidadeInicial, BigDecimal::add);
        }

        BigDecimal valorFinal() {
            return periodo.values().stream().map(TotalMovimentado::valorComSinal)
                    .reduce(valorInicial, BigDecimal::add);
        }
    }
}
