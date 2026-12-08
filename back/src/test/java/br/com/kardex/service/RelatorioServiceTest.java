package br.com.kardex.service;

import br.com.kardex.controller.response.BalancoProdutoResponse;
import br.com.kardex.controller.response.BalancoResponse;
import br.com.kardex.controller.response.GiroProdutoResponse;
import br.com.kardex.controller.response.GiroResponse;
import br.com.kardex.domain.Fabrica;
import br.com.kardex.domain.Produto;
import br.com.kardex.domain.TipoMovimentacao;
import br.com.kardex.exception.RegraNegocioException;
import br.com.kardex.repository.MovimentacaoRepository;
import br.com.kardex.repository.ProdutoRepository;
import br.com.kardex.repository.TotalMovimentado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static br.com.kardex.domain.Fabrica.bd;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.when;

/** Contas dos relatórios com totais inventados (o GROUP BY do banco é um mock). */
@ExtendWith(MockitoExtension.class)
class RelatorioServiceTest {

    // Período de 30 dias: 01/11 a 30/11.
    private static final LocalDate INICIO = LocalDate.of(2026, 11, 1);
    private static final LocalDate FIM = LocalDate.of(2026, 11, 30);

    @Mock
    private MovimentacaoRepository movimentacaoRepository;
    @Mock
    private ProdutoRepository produtoRepository;

    private RelatorioService service;
    private Produto leite;

    @BeforeEach
    void setUp() {
        ZoneId fuso = ZoneId.of("America/Sao_Paulo");
        Clock relogio = Clock.fixed(Fabrica.HOJE.atTime(10, 0).atZone(fuso).toInstant(), fuso);
        service = new RelatorioService(movimentacaoRepository, produtoRepository, relogio);

        leite = Fabrica.perecivel();
        ReflectionTestUtils.setField(leite, "id", 1L);
    }

    /**
     * Antes do período entraram 100 un (R$ 400). No período: +40 un (R$ 160), -60 un vendidas (R$ 240),
     * -5 un de perda (R$ 20) e +1 un de ajuste (R$ 4).
     */
    private void cenarioDoLeite() {
        when(movimentacaoRepository.totaisAntesDe(INICIO.atStartOfDay())).thenReturn(List.of(
                total(1L, TipoMovimentacao.ENTRADA, "100", "400.00")));
        when(movimentacaoRepository.totaisEntre(INICIO.atStartOfDay(), FIM.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(
                        total(1L, TipoMovimentacao.ENTRADA, "40", "160.00"),
                        total(1L, TipoMovimentacao.SAIDA, "60", "240.00"),
                        total(1L, TipoMovimentacao.PERDA, "5", "20.00"),
                        total(1L, TipoMovimentacao.AJUSTE_POSITIVO, "1", "4.00")));
        when(produtoRepository.findAllById(Set.of(1L))).thenReturn(List.of(leite));
    }

    @Test
    void giroEhSaidasSobreEstoqueMedio() {
        cenarioDoLeite();

        GiroResponse giro = service.giro(INICIO, FIM);

        GiroProdutoResponse linha = giro.produtos().get(0);
        assertThat(linha.estoqueInicial()).isEqualByComparingTo("100");
        assertThat(linha.estoqueFinal()).isEqualByComparingTo("76");   // 100 + 40 - 60 - 5 + 1
        assertThat(linha.estoqueMedio()).isEqualByComparingTo("88");   // (100 + 76) / 2
        assertThat(linha.saidas()).isEqualByComparingTo("60");
        assertThat(linha.perdas()).isEqualByComparingTo("5");
        assertThat(linha.giro()).isEqualByComparingTo("0.68");         // 60 / 88
        assertThat(linha.coberturaDias()).isEqualByComparingTo("38.0"); // 76 un ÷ (60 un / 30 dias)

        assertThat(giro.dias()).isEqualTo(30);
        assertThat(giro.custoDasSaidas()).isEqualByComparingTo("240.00");
        assertThat(giro.estoqueMedioValor()).isEqualByComparingTo("352.00"); // (400 + 304) / 2
        assertThat(giro.giroGeral()).isEqualByComparingTo("0.68");
    }

    @Test
    void balancoFechaPorProdutoENoTotal() {
        cenarioDoLeite();

        BalancoResponse balanco = service.balanco(INICIO, FIM);

        BalancoProdutoResponse linha = balanco.produtos().get(0);
        assertThat(linha.estoqueInicial()).isEqualByComparingTo("400.00");
        assertThat(linha.entradas()).isEqualByComparingTo("160.00");
        assertThat(linha.saidas()).isEqualByComparingTo("240.00");
        assertThat(linha.perdas()).isEqualByComparingTo("20.00");
        assertThat(linha.ajustes()).isEqualByComparingTo("4.00");
        assertThat(linha.estoqueFinal()).isEqualByComparingTo("304.00");
        assertThat(balanco.total().estoqueFinal()).isEqualByComparingTo("304.00");
        assertThat(balanco.total().nome()).isEqualTo("Total");
    }

    @Test
    void produtoSemEstoqueNoInicioESemMovimentoNoPeriodoFicaDeFora() {
        when(movimentacaoRepository.totaisAntesDe(any())).thenReturn(List.of(
                total(1L, TipoMovimentacao.ENTRADA, "10", "40.00"),
                total(1L, TipoMovimentacao.SAIDA, "10", "40.00")));
        when(movimentacaoRepository.totaisEntre(any(), any())).thenReturn(List.of());
        when(produtoRepository.findAllById(anySet())).thenReturn(List.of(leite));

        assertThat(service.giro(INICIO, FIM).produtos()).isEmpty();
    }

    @Test
    void semEstoqueMedioOGiroFicaNuloEmVezDeDividirPorZero() {
        when(movimentacaoRepository.totaisAntesDe(any())).thenReturn(List.of());
        when(movimentacaoRepository.totaisEntre(any(), any())).thenReturn(List.of(
                total(1L, TipoMovimentacao.ENTRADA, "5", "20.00"),
                total(1L, TipoMovimentacao.SAIDA, "5", "20.00")));
        when(produtoRepository.findAllById(anySet())).thenReturn(List.of(leite));

        GiroProdutoResponse linha = service.giro(INICIO, FIM).produtos().get(0);

        assertThat(linha.estoqueMedio()).isZero();
        assertThat(linha.giro()).isNull();
        assertThat(linha.coberturaDias()).isEqualByComparingTo("0"); // vendeu tudo: estoque final zero
    }

    @Test
    void periodoInvalidoEhRecusado() {
        assertThatThrownBy(() -> service.giro(FIM, INICIO))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("A data inicial deve ser anterior ou igual à final");
        assertThatThrownBy(() -> service.balanco(INICIO.minusYears(2), FIM))
                .hasMessage("O período pode ter no máximo 366 dias");
    }

    private static TotalMovimentado total(Long produtoId, TipoMovimentacao tipo, String quantidade, String valor) {
        return new TotalMovimentado(produtoId, tipo, bd(quantidade), bd(valor));
    }
}
