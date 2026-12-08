package br.com.kardex.domain;

import br.com.kardex.exception.RegraNegocioException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static br.com.kardex.domain.Fabrica.HOJE;
import static br.com.kardex.domain.Fabrica.bd;
import static br.com.kardex.domain.Fabrica.em;
import static br.com.kardex.domain.Fabrica.hoje;
import static br.com.kardex.domain.Fabrica.lote;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Regras do estoque, testadas sem Spring e sem banco. */
class ProdutoTest {

    @Nested
    class Cadastro {

        @Test
        void skuEhNormalizadoParaMaiusculas() {
            Produto produto = new Produto("  lat-leite-1l ", "Leite", null, Fabrica.categoria(), UnidadeMedida.UN,
                    bd("4"), bd("6"), bd("10"), true, HOJE.atStartOfDay());

            assertThat(produto.getSku()).isEqualTo("LAT-LEITE-1L");
            assertThat(produto.getEstoqueAtual()).isZero();
            assertThat(produto.isAtivo()).isTrue();
        }

        @Test
        void skuComEspacoOuCurtoDemaisEhRecusado() {
            assertThatThrownBy(() -> Produto.normalizarSku("LEITE 1L")).isInstanceOf(RegraNegocioException.class);
            assertThatThrownBy(() -> Produto.normalizarSku("AB")).isInstanceOf(RegraNegocioException.class);
            assertThatThrownBy(() -> Produto.normalizarSku("-LEITE")).isInstanceOf(RegraNegocioException.class);
        }

        @Test
        void precoDeVendaNaoPodeSerMenorQueOCusto() {
            Produto produto = Fabrica.perecivel();

            assertThatThrownBy(() -> produto.alterar("Leite", null, Fabrica.categoria(), bd("5.00"), bd("4.99"),
                    bd("10")))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessage("O preço de venda não pode ser menor que o preço de custo");
        }

        @Test
        void estoqueMinimoDeProdutoPorUnidadeNaoAceitaFracao() {
            Produto produto = Fabrica.perecivel(UnidadeMedida.UN);

            assertThatThrownBy(() -> produto.alterar("Leite", null, Fabrica.categoria(), bd("4"), bd("6"),
                    bd("2.5")))
                    .hasMessage("Produtos contados em un aceitam só quantidades inteiras");
        }
    }

    @Nested
    class DarEntrada {

        @Test
        void entradaCriaUmLoteESomaNoEstoque() {
            Produto produto = Fabrica.perecivel();

            Entrada entrada = produto.darEntrada(" lt01 ", HOJE.plusDays(30), bd("10"),
                    null, "NF 123", hoje());

            Lote lote = entrada.lote();
            Movimentacao movimentacao = entrada.movimentacao();
            assertThat(lote.getCodigo()).isEqualTo("LT01");
            assertThat(lote.getSaldo()).isEqualByComparingTo("10");
            assertThat(lote.getCustoUnitario()).isEqualByComparingTo("4.00"); // sem custo: o do produto
            assertThat(produto.getEstoqueAtual()).isEqualByComparingTo("10");

            assertThat(movimentacao.getTipo()).isEqualTo(TipoMovimentacao.ENTRADA);
            assertThat(movimentacao.getQuantidade()).isEqualByComparingTo("10");
            assertThat(movimentacao.getSaldoLoteApos()).isEqualByComparingTo("10");
            assertThat(movimentacao.getEstoqueProdutoApos()).isEqualByComparingTo("10");
            assertThat(movimentacao.getUsuario()).isEqualTo("operador");
            assertThat(movimentacao.getMotivo()).isEqualTo("NF 123");
            assertThat(movimentacao.getCodigoOperacao()).isNotBlank();
        }

        @Test
        void produtoPerecivelExigeValidade() {
            assertThatThrownBy(() -> Fabrica.perecivel().darEntrada("LT01", null, bd("10"), null, null, hoje()))
                    .hasMessage("Produto perecível: informe a validade do lote");
        }

        @Test
        void produtoNaoPerecivelNaoTemValidade() {
            assertThatThrownBy(() -> Fabrica.naoPerecivel().darEntrada("LT01", HOJE.plusDays(30), bd("10"), null,
                    null, hoje()))
                    .hasMessage("Produto não perecível não tem validade");
        }

        @Test
        void loteJaVencidoNaoEntraMasOQueVenceHojeEntra() {
            Produto produto = Fabrica.perecivel();

            assertThatThrownBy(() -> produto.darEntrada("LT01", HOJE.minusDays(1), bd("10"), null, null, hoje()))
                    .hasMessage("Lote vencido não pode entrar no estoque");
            assertThat(produto.darEntrada("LT02", HOJE, bd("10"), null, null, hoje()).lote().getSaldo())
                    .isEqualByComparingTo("10");
        }

        @Test
        void quantidadeRespeitaAUnidadeDeMedida() {
            Produto leite = Fabrica.perecivel(UnidadeMedida.UN);
            Produto queijo = Fabrica.perecivel(UnidadeMedida.KG);
            LocalDate validade = HOJE.plusDays(10);

            assertThatThrownBy(() -> leite.darEntrada("LT01", validade, bd("1.5"), null, null, hoje()))
                    .hasMessage("Produtos contados em un aceitam só quantidades inteiras");
            assertThatThrownBy(() -> queijo.darEntrada("QJ01", validade, bd("1.2345"), null, null, hoje()))
                    .hasMessage("A quantidade pode ter no máximo 3 casas decimais");
            assertThatThrownBy(() -> queijo.darEntrada("QJ02", validade, bd("0"), null, null, hoje()))
                    .hasMessage("A quantidade deve ser maior que zero");

            // 1,500 kg é o mesmo que 1,5: zeros à direita não contam como casas.
            assertThat(leite.darEntrada("LT02", validade, bd("2.000"), null, null, hoje())).isNotNull();
            assertThat(queijo.darEntrada("QJ03", validade, bd("1.250"), null, null, hoje())).isNotNull();
        }
    }

    @Nested
    class DarSaida {

        @Test
        void saiPrimeiroOLoteQueVencePrimeiroMesmoTendoEntradoDepois() {
            Produto produto = Fabrica.perecivel();
            Lote venceDepois = lote(produto, "A", 30, "10", -5);
            Lote vencePrimeiro = lote(produto, "B", 10, "10", -1);

            List<Movimentacao> movimentacoes = produto.darSaida(List.of(venceDepois, vencePrimeiro), bd("4"),
                    "Venda", hoje());

            assertThat(movimentacoes).singleElement()
                    .satisfies(movimentacao -> assertThat(movimentacao.getLote()).isSameAs(vencePrimeiro));
            assertThat(vencePrimeiro.getSaldo()).isEqualByComparingTo("6");
            assertThat(venceDepois.getSaldo()).isEqualByComparingTo("10");
            assertThat(produto.getEstoqueAtual()).isEqualByComparingTo("16");
        }

        @Test
        void quandoUmLoteNaoBastaPassaParaOProximoComOMesmoCodigoDeOperacao() {
            Produto produto = Fabrica.perecivel();
            Lote primeiro = lote(produto, "A", 5, "4", -3);
            Lote segundo = lote(produto, "B", 20, "10", -3);

            List<Movimentacao> movimentacoes = produto.darSaida(List.of(segundo, primeiro), bd("6"), null, hoje());

            assertThat(movimentacoes).hasSize(2);
            assertThat(movimentacoes).extracting(Movimentacao::getLote).containsExactly(primeiro, segundo);
            assertThat(movimentacoes).extracting(m -> m.getQuantidade().intValue()).containsExactly(4, 2);
            assertThat(movimentacoes).extracting(m -> m.getSaldoLoteApos().intValue()).containsExactly(0, 8);
            assertThat(movimentacoes).extracting(m -> m.getEstoqueProdutoApos().intValue()).containsExactly(10, 8);
            assertThat(movimentacoes).extracting(Movimentacao::getCodigoOperacao).containsOnly(
                    movimentacoes.get(0).getCodigoOperacao());
        }

        @Test
        void semValidadeSaiPrimeiroOQueEntrouPrimeiro() {
            Produto produto = Fabrica.naoPerecivel();
            Lote antigo = lote(produto, "DT-ANTIGO", null, "5", -10);
            Lote novo = lote(produto, "DT-NOVO", null, "5", -2);

            List<Movimentacao> movimentacoes = produto.darSaida(List.of(novo, antigo), bd("3"), null, hoje());

            assertThat(movimentacoes).singleElement()
                    .satisfies(movimentacao -> assertThat(movimentacao.getLote()).isSameAs(antigo));
        }

        @Test
        void loteVencidoNaoSaiNaVenda() {
            Produto produto = Fabrica.perecivel();
            Lote vencido = lote(produto, "VENCIDO", -1, "5", -20);
            Lote bom = lote(produto, "BOM", 30, "5", -2);

            List<Movimentacao> movimentacoes = produto.darSaida(List.of(vencido, bom), bd("2"), null, hoje());

            assertThat(movimentacoes).singleElement()
                    .satisfies(movimentacao -> assertThat(movimentacao.getLote()).isSameAs(bom));
            assertThat(vencido.getSaldo()).isEqualByComparingTo("5");
        }

        @Test
        void estoqueInsuficienteAvisaQuantoHaEmLotesVencidosENaoMexeEmNada() {
            Produto produto = Fabrica.perecivel();
            Lote vencido = lote(produto, "VENCIDO", -1, "5", -20);
            Lote bom = lote(produto, "BOM", 30, "3", -2);

            assertThatThrownBy(() -> produto.darSaida(List.of(vencido, bom), bd("4"), null, hoje()))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessage("Estoque insuficiente. Disponível: 3 un. Há 5 un em lotes vencidos: registre a perda deles");

            assertThat(bom.getSaldo()).isEqualByComparingTo("3");
            assertThat(produto.getEstoqueAtual()).isEqualByComparingTo("8");
        }

        @Test
        void loteDeOutroProdutoEhRecusado() {
            Produto leite = Fabrica.perecivel();
            Lote loteDoDetergente = lote(Fabrica.naoPerecivel(), "DT01", null, "5", -1);

            assertThatThrownBy(() -> leite.darSaida(List.of(loteDoDetergente), bd("1"), null, hoje()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    class PerdaEAjuste {

        @Test
        void perdaBaixaDoLoteIndicadoEExigeMotivo() {
            Produto produto = Fabrica.perecivel();
            Lote lote = lote(produto, "LT01", -1, "6", -20);

            assertThatThrownBy(() -> produto.registrarPerda(lote, bd("6"), "  ", hoje()))
                    .hasMessage("Informe o motivo: perdas e ajustes precisam de justificativa");

            Movimentacao perda = produto.registrarPerda(lote, bd("6"), "Lote vencido", hoje());

            assertThat(perda.getTipo()).isEqualTo(TipoMovimentacao.PERDA);
            assertThat(perda.quantidadeComSinal()).isEqualByComparingTo("-6");
            assertThat(lote.getSaldo()).isZero();
            assertThat(produto.getEstoqueAtual()).isZero();
        }

        @Test
        void perdaMaiorQueOSaldoDoLoteEhRecusada() {
            Produto produto = Fabrica.perecivel();
            Lote lote = lote(produto, "LT01", 10, "3", -1);

            assertThatThrownBy(() -> produto.registrarPerda(lote, bd("4"), "Quebra", hoje()))
                    .hasMessage("O lote LT01 tem só 3 un");
        }

        @Test
        void ajusteLevaOSaldoAoQueFoiContado() {
            Produto produto = Fabrica.naoPerecivel();
            Lote lote = lote(produto, "DT01", null, "10", -5);

            Movimentacao sobra = produto.ajustarLote(lote, bd("12"), "Inventário", hoje());
            assertThat(sobra.getTipo()).isEqualTo(TipoMovimentacao.AJUSTE_POSITIVO);
            assertThat(sobra.getQuantidade()).isEqualByComparingTo("2");

            Movimentacao falta = produto.ajustarLote(lote, bd("9"), "Inventário", em(1));
            assertThat(falta.getTipo()).isEqualTo(TipoMovimentacao.AJUSTE_NEGATIVO);
            assertThat(falta.getQuantidade()).isEqualByComparingTo("3");

            assertThat(lote.getSaldo()).isEqualByComparingTo("9");
            assertThat(produto.getEstoqueAtual()).isEqualByComparingTo("9");
        }

        @Test
        void ajusteIgualAoSaldoNaoGeraMovimentacao() {
            Produto produto = Fabrica.naoPerecivel();
            Lote lote = lote(produto, "DT01", null, "10", -5);

            assertThatThrownBy(() -> produto.ajustarLote(lote, bd("10"), "Inventário", hoje()))
                    .hasMessage("A contagem é igual ao saldo do lote: não há o que ajustar");
        }
    }

    @Nested
    class Situacao {

        @Test
        void abaixoDoMinimoEhEstritamenteMenor() {
            Produto produto = Fabrica.perecivel(); // mínimo 10
            Lote lote = lote(produto, "LT01", 30, "10", -1);
            assertThat(produto.isAbaixoDoMinimo()).isFalse(); // 10 não está abaixo de 10

            produto.darSaida(List.of(lote), bd("1"), null, hoje());
            assertThat(produto.isAbaixoDoMinimo()).isTrue();
        }

        @Test
        void soInativaComEstoqueZeradoEInativoNaoMovimenta() {
            Produto produto = Fabrica.perecivel();
            Lote lote = lote(produto, "LT01", 30, "2", -1);

            assertThatThrownBy(produto::inativar)
                    .hasMessage("Só é possível inativar um produto com estoque zerado. Estoque atual: 2 un");

            produto.darSaida(List.of(lote), bd("2"), null, hoje());
            produto.inativar();

            assertThatThrownBy(() -> produto.darEntrada("LT02", HOJE.plusDays(5), bd("1"), null, null, hoje()))
                    .hasMessage("O produto LAT-LEITE-1L está inativo");
        }
    }
}
