package br.com.kardex.service;

import br.com.kardex.controller.request.EntradaRequest;
import br.com.kardex.controller.request.PerdaRequest;
import br.com.kardex.controller.request.SaidaRequest;
import br.com.kardex.controller.response.OperacaoResponse;
import br.com.kardex.domain.Fabrica;
import br.com.kardex.domain.Lote;
import br.com.kardex.domain.Movimentacao;
import br.com.kardex.domain.Produto;
import br.com.kardex.domain.TipoMovimentacao;
import br.com.kardex.exception.ConflitoException;
import br.com.kardex.exception.RecursoNaoEncontradoException;
import br.com.kardex.repository.LoteRepository;
import br.com.kardex.repository.MovimentacaoRepository;
import br.com.kardex.repository.ProdutoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static br.com.kardex.domain.Fabrica.bd;
import static br.com.kardex.domain.Fabrica.lote;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes unitários do MovimentacaoService com Mockito: os repositórios são
 * mocks, então o teste confere só a orquestração (o que é travado, buscado e salvo).
 */
@ExtendWith(MockitoExtension.class)
class MovimentacaoServiceTest {

    private static final LocalDateTime AGORA = Fabrica.HOJE.atTime(10, 0);

    @Mock
    private ProdutoRepository produtoRepository;
    @Mock
    private LoteRepository loteRepository;
    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    private MovimentacaoService service;
    private Produto produto;

    @BeforeEach
    void setUp() {
        ZoneId fuso = ZoneId.of("America/Sao_Paulo");
        Clock relogio = Clock.fixed(AGORA.atZone(fuso).toInstant(), fuso);
        service = new MovimentacaoService(produtoRepository, loteRepository, movimentacaoRepository, relogio);

        produto = Fabrica.perecivel();
        ReflectionTestUtils.setField(produto, "id", 1L);
    }

    @Test
    void saidaTravaOProdutoAntesDeBuscarOsLotesESalvaUmaMovimentacaoPorLote() {
        Lote vencePrimeiro = lote(produto, "A", 5, "4", -3);
        Lote venceDepois = lote(produto, "B", 20, "10", -3);
        when(produtoRepository.travar(1L)).thenReturn(Optional.of(produto));
        when(loteRepository.comSaldo(1L)).thenReturn(List.of(venceDepois, vencePrimeiro));

        OperacaoResponse resposta = service.registrarSaida(new SaidaRequest(1L, bd("6"), "Venda"), "operador");

        InOrder ordem = inOrder(produtoRepository, loteRepository);
        ordem.verify(produtoRepository).travar(1L);
        ordem.verify(loteRepository).comSaldo(1L);

        ArgumentCaptor<Movimentacao> salvas = ArgumentCaptor.forClass(Movimentacao.class);
        verify(movimentacaoRepository, times(2)).save(salvas.capture());
        assertThat(salvas.getAllValues()).extracting(m -> m.getLote().getCodigo()).containsExactly("A", "B");
        assertThat(salvas.getAllValues()).allSatisfy(m -> {
            assertThat(m.getUsuario()).isEqualTo("operador");
            assertThat(m.getDataHora()).isEqualTo(AGORA); // o "agora" vem do relógio injetado
        });

        assertThat(resposta.tipo()).isEqualTo(TipoMovimentacao.SAIDA);
        assertThat(resposta.quantidade()).isEqualByComparingTo("6");
        assertThat(resposta.estoqueAtual()).isEqualByComparingTo("8");
        assertThat(resposta.movimentacoes()).hasSize(2);
    }

    @Test
    void entradaSalvaOLoteAntesDaMovimentacao() {
        when(produtoRepository.travar(1L)).thenReturn(Optional.of(produto));

        service.registrarEntrada(new EntradaRequest(1L, "lt01", Fabrica.HOJE.plusDays(30), bd("10"), null, null),
                "operador");

        verify(loteRepository).existsByProdutoIdAndCodigo(1L, "LT01");
        InOrder ordem = inOrder(loteRepository, movimentacaoRepository);
        ordem.verify(loteRepository).save(any(Lote.class));
        ordem.verify(movimentacaoRepository).save(any(Movimentacao.class));
    }

    @Test
    void entradaComCodigoDeLoteRepetidoVolta409SemSalvarNada() {
        when(produtoRepository.travar(1L)).thenReturn(Optional.of(produto));
        when(loteRepository.existsByProdutoIdAndCodigo(1L, "LT01")).thenReturn(true);

        EntradaRequest request = new EntradaRequest(1L, "LT01", Fabrica.HOJE.plusDays(30), bd("10"), null, null);
        assertThatThrownBy(() -> service.registrarEntrada(request, "operador"))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("O lote LT01 já foi registrado para o produto LAT-LEITE-1L");

        verify(loteRepository, never()).save(any());
        verify(movimentacaoRepository, never()).save(any());
        assertThat(produto.getEstoqueAtual()).isZero();
    }

    @Test
    void perdaDescobreOProdutoTravaESoDepoisLeOLote() {
        Lote lote = lote(produto, "A", -1, "6", -20);
        when(loteRepository.buscarProdutoId(7L)).thenReturn(Optional.of(1L));
        when(produtoRepository.travar(1L)).thenReturn(Optional.of(produto));
        when(loteRepository.findById(7L)).thenReturn(Optional.of(lote));

        OperacaoResponse resposta = service.registrarPerda(new PerdaRequest(7L, bd("6"), "Lote vencido"), "admin");

        InOrder ordem = inOrder(loteRepository, produtoRepository);
        ordem.verify(loteRepository).buscarProdutoId(7L);
        ordem.verify(produtoRepository).travar(1L);
        ordem.verify(loteRepository).findById(7L);

        assertThat(resposta.tipo()).isEqualTo(TipoMovimentacao.PERDA);
        assertThat(resposta.movimentacoes().get(0).motivo()).isEqualTo("Lote vencido");
        assertThat(resposta.movimentacoes().get(0).usuario()).isEqualTo("admin");
    }

    @Test
    void produtoOuLoteInexistenteVolta404() {
        when(produtoRepository.travar(99L)).thenReturn(Optional.empty());
        when(loteRepository.buscarProdutoId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.registrarSaida(new SaidaRequest(99L, bd("1"), null), "operador"))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Produto não encontrado");
        assertThatThrownBy(() -> service.registrarPerda(new PerdaRequest(99L, bd("1"), "x"), "admin"))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Lote não encontrado");
    }
}
