package br.com.kardex.service;

import br.com.kardex.config.AlertasProperties;
import br.com.kardex.controller.request.AlterarProdutoRequest;
import br.com.kardex.controller.request.ProdutoRequest;
import br.com.kardex.controller.response.LoteResponse;
import br.com.kardex.controller.response.ProdutoDetalheResponse;
import br.com.kardex.controller.response.ProdutoResponse;
import br.com.kardex.domain.Categoria;
import br.com.kardex.domain.Lote;
import br.com.kardex.domain.Produto;
import br.com.kardex.exception.ConflitoException;
import br.com.kardex.exception.RecursoNaoEncontradoException;
import br.com.kardex.mapper.LoteMapper;
import br.com.kardex.mapper.ProdutoMapper;
import br.com.kardex.repository.LoteRepository;
import br.com.kardex.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Cadastro e consulta de produtos. As movimentações ficam no MovimentacaoService. */
@Service
@RequiredArgsConstructor
public class ProdutoService {

    private final ProdutoRepository produtoRepository;
    private final LoteRepository loteRepository;
    private final CategoriaService categoriaService;
    private final AlertasProperties alertas;
    private final Clock clock;

    @Transactional
    public ProdutoResponse cadastrar(ProdutoRequest request) {
        String sku = Produto.normalizarSku(request.sku());
        if (produtoRepository.existsBySku(sku)) {
            throw new ConflitoException("Já existe um produto com o SKU " + sku);
        }
        Categoria categoria = categoriaService.buscar(request.categoriaId());

        Produto produto = new Produto(sku, request.nome(), request.descricao(), categoria, request.unidadeMedida(),
                request.precoCusto(), request.precoVenda(), request.estoqueMinimo(), request.perecivel(),
                LocalDateTime.now(clock));
        return ProdutoMapper.toResponse(produtoRepository.save(produto));
    }

    @Transactional
    public ProdutoResponse alterar(Long id, AlterarProdutoRequest request) {
        Produto produto = buscar(id);
        Categoria categoria = categoriaService.buscar(request.categoriaId());
        produto.alterar(request.nome(), request.descricao(), categoria, request.precoCusto(), request.precoVenda(),
                request.estoqueMinimo());
        return ProdutoMapper.toResponse(produto);
    }

    /** Filtros opcionais. Por padrão, só produtos ativos. */
    @Transactional(readOnly = true)
    public List<ProdutoResponse> listar(Long categoriaId, String busca, boolean incluirInativos,
                                        boolean abaixoDoMinimo) {
        String termo = busca == null || busca.isBlank() ? null : busca.trim();
        return produtoRepository.listar(categoriaId, termo, incluirInativos, abaixoDoMinimo).stream()
                .map(ProdutoMapper::toResponse)
                .toList();
    }

    /** O produto com os lotes que têm saldo, na ordem em que vão sair. */
    @Transactional(readOnly = true)
    public ProdutoDetalheResponse detalhar(Long id) {
        Produto produto = buscar(id);
        LocalDate hoje = LocalDate.now(clock);
        List<Lote> lotes = loteRepository.comSaldo(id).stream()
                .sorted(Lote.ORDEM_DE_SAIDA)
                .toList();

        BigDecimal vencido = lotes.stream()
                .filter(lote -> lote.isVencido(hoje))
                .map(Lote::getSaldo)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal valor = lotes.stream()
                .map(Lote::valorEmEstoque)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ProdutoDetalheResponse(ProdutoMapper.toResponse(produto),
                produto.getEstoqueAtual().subtract(vencido), vencido, valor,
                lotes.stream().map(lote -> LoteMapper.toResponse(lote, hoje, alertas.diasAntecedencia())).toList());
    }

    /** Todos os lotes que já entraram, inclusive os que zeraram. */
    @Transactional(readOnly = true)
    public List<LoteResponse> lotes(Long id) {
        buscar(id);
        LocalDate hoje = LocalDate.now(clock);
        return loteRepository.todosDoProduto(id).stream()
                .map(lote -> LoteMapper.toResponse(lote, hoje, alertas.diasAntecedencia()))
                .toList();
    }

    /** Trava o produto para uma entrada não acontecer no meio da inativação. */
    @Transactional
    public ProdutoResponse inativar(Long id) {
        Produto produto = produtoRepository.travar(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado"));
        produto.inativar();
        return ProdutoMapper.toResponse(produto);
    }

    @Transactional
    public ProdutoResponse reativar(Long id) {
        Produto produto = buscar(id);
        produto.reativar();
        return ProdutoMapper.toResponse(produto);
    }

    private Produto buscar(Long id) {
        return produtoRepository.buscarComCategoria(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado"));
    }
}
