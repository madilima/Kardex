package br.com.kardex.service;

import br.com.kardex.controller.request.AjusteRequest;
import br.com.kardex.controller.request.EntradaRequest;
import br.com.kardex.controller.request.PerdaRequest;
import br.com.kardex.controller.request.SaidaRequest;
import br.com.kardex.controller.response.MovimentacaoResponse;
import br.com.kardex.controller.response.OperacaoResponse;
import br.com.kardex.controller.response.PaginaResponse;
import br.com.kardex.domain.Entrada;
import br.com.kardex.domain.Lote;
import br.com.kardex.domain.Movimentacao;
import br.com.kardex.domain.Produto;
import br.com.kardex.domain.Responsavel;
import br.com.kardex.domain.TipoMovimentacao;
import br.com.kardex.domain.Usuario;
import br.com.kardex.exception.ConflitoException;
import br.com.kardex.exception.RecursoNaoEncontradoException;
import br.com.kardex.mapper.MovimentacaoMapper;
import br.com.kardex.repository.LoteRepository;
import br.com.kardex.repository.MovimentacaoRepository;
import br.com.kardex.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Casos de uso de movimentação. As regras (FEFO, validade, motivo, unidade)
 * ficam em Produto; aqui travamos o produto, buscamos os lotes, chamamos o
 * domínio e gravamos as movimentações geradas.
 *
 * Toda operação começa travando o produto (SELECT ... FOR UPDATE): duas saídas
 * simultâneas do mesmo produto acontecem uma depois da outra.
 */
@Service
@RequiredArgsConstructor
public class MovimentacaoService {

    private final ProdutoRepository produtoRepository;
    private final LoteRepository loteRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final Clock clock;

    @Transactional
    public OperacaoResponse registrarEntrada(EntradaRequest request, String usuario) {
        Produto produto = travarProduto(request.produtoId());

        String codigoLote = Lote.normalizarCodigo(request.codigoLote());
        if (loteRepository.existsByProdutoIdAndCodigo(produto.getId(), codigoLote)) {
            throw new ConflitoException("O lote " + codigoLote + " já foi registrado para o produto " + produto.getSku());
        }

        Entrada entrada = produto.darEntrada(codigoLote, request.validade(), request.quantidade(),
                request.custoUnitario(), request.observacao(), responsavel(usuario));
        loteRepository.save(entrada.lote());
        return salvar(List.of(entrada.movimentacao()));
    }

    @Transactional
    public OperacaoResponse registrarSaida(SaidaRequest request, String usuario) {
        Produto produto = travarProduto(request.produtoId());
        List<Lote> lotes = loteRepository.comSaldo(produto.getId());

        return salvar(produto.darSaida(lotes, request.quantidade(), request.observacao(), responsavel(usuario)));
    }

    @Transactional
    public OperacaoResponse registrarPerda(PerdaRequest request, String usuario) {
        Produto produto = travarProdutoDoLote(request.loteId());
        Lote lote = buscarLote(request.loteId());

        return salvar(List.of(produto.registrarPerda(lote, request.quantidade(), request.motivo(),
                responsavel(usuario))));
    }

    @Transactional
    public OperacaoResponse ajustar(AjusteRequest request, String usuario) {
        Produto produto = travarProdutoDoLote(request.loteId());
        Lote lote = buscarLote(request.loteId());

        return salvar(List.of(produto.ajustarLote(lote, request.contagem(), request.motivo(),
                responsavel(usuario))));
    }

    /** Histórico paginado. Sem datas, os últimos 30 dias. */
    @Transactional(readOnly = true)
    public PaginaResponse<MovimentacaoResponse> listar(LocalDate inicio, LocalDate fim, Long produtoId,
                                                       TipoMovimentacao tipo, String usuario, int pagina,
                                                       int tamanho) {
        Periodo periodo = Periodo.de(inicio, fim, LocalDate.now(clock));
        String login = usuario == null || usuario.isBlank() ? null : Usuario.normalizarLogin(usuario);

        return PaginaResponse.de(
                movimentacaoRepository.buscar(periodo.comeco(), periodo.fimExclusivo(), produtoId, tipo, login,
                        PageRequest.of(pagina, tamanho)),
                MovimentacaoMapper::toResponse);
    }

    private OperacaoResponse salvar(List<Movimentacao> movimentacoes) {
        movimentacoes.forEach(movimentacaoRepository::save);
        return MovimentacaoMapper.toOperacao(movimentacoes);
    }

    private Responsavel responsavel(String usuario) {
        return new Responsavel(usuario, LocalDateTime.now(clock));
    }

    private Produto travarProduto(Long produtoId) {
        return produtoRepository.travar(produtoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado"));
    }

    /**
     * Perdas e ajustes chegam pelo lote. Primeiro descobrimos de qual produto ele é
     * (só o id), travamos o produto e só depois lemos o lote: assim o saldo lido
     * já é o definitivo, sem risco de outra operação mudar no meio.
     */
    private Produto travarProdutoDoLote(Long loteId) {
        Long produtoId = loteRepository.buscarProdutoId(loteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Lote não encontrado"));
        return travarProduto(produtoId);
    }

    private Lote buscarLote(Long loteId) {
        return loteRepository.findById(loteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Lote não encontrado"));
    }
}
