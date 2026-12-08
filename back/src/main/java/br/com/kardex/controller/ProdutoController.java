package br.com.kardex.controller;

import br.com.kardex.controller.request.AlterarProdutoRequest;
import br.com.kardex.controller.request.ProdutoRequest;
import br.com.kardex.controller.response.LoteResponse;
import br.com.kardex.controller.response.ProdutoDetalheResponse;
import br.com.kardex.controller.response.ProdutoResponse;
import br.com.kardex.service.ProdutoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/produtos")
@RequiredArgsConstructor
public class ProdutoController {

    private final ProdutoService produtoService;

    /** GET /produtos?categoriaId=1&busca=leite&abaixoDoMinimo=true&incluirInativos=false */
    @GetMapping
    public List<ProdutoResponse> listar(@RequestParam(required = false) Long categoriaId,
                                        @RequestParam(required = false) String busca,
                                        @RequestParam(defaultValue = "false") boolean incluirInativos,
                                        @RequestParam(defaultValue = "false") boolean abaixoDoMinimo) {
        return produtoService.listar(categoriaId, busca, incluirInativos, abaixoDoMinimo);
    }

    /** O produto e os lotes com saldo, na ordem em que vão sair (FEFO/FIFO). */
    @GetMapping("/{id}")
    public ProdutoDetalheResponse detalhar(@PathVariable Long id) {
        return produtoService.detalhar(id);
    }

    /** Todos os lotes do produto, inclusive os que já zeraram. */
    @GetMapping("/{id}/lotes")
    public List<LoteResponse> lotes(@PathVariable Long id) {
        return produtoService.lotes(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProdutoResponse cadastrar(@Valid @RequestBody ProdutoRequest request) {
        return produtoService.cadastrar(request);
    }

    @PutMapping("/{id}")
    public ProdutoResponse alterar(@PathVariable Long id, @Valid @RequestBody AlterarProdutoRequest request) {
        return produtoService.alterar(id, request);
    }

    @PatchMapping("/{id}/inativar")
    public ProdutoResponse inativar(@PathVariable Long id) {
        return produtoService.inativar(id);
    }

    @PatchMapping("/{id}/reativar")
    public ProdutoResponse reativar(@PathVariable Long id) {
        return produtoService.reativar(id);
    }
}
