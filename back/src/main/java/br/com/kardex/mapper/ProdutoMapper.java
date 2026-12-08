package br.com.kardex.mapper;

import br.com.kardex.controller.response.EstoqueBaixoResponse;
import br.com.kardex.controller.response.ProdutoResponse;
import br.com.kardex.domain.Produto;

public final class ProdutoMapper {

    private ProdutoMapper() {
    }

    public static ProdutoResponse toResponse(Produto produto) {
        return new ProdutoResponse(
                produto.getId(),
                produto.getSku(),
                produto.getNome(),
                produto.getDescricao(),
                produto.getCategoria().getId(),
                produto.getCategoria().getNome(),
                produto.getUnidadeMedida(),
                produto.getPrecoCusto(),
                produto.getPrecoVenda(),
                produto.getEstoqueMinimo(),
                produto.getEstoqueAtual(),
                produto.isPerecivel(),
                produto.isAtivo(),
                produto.isAbaixoDoMinimo());
    }

    public static EstoqueBaixoResponse toEstoqueBaixo(Produto produto) {
        return new EstoqueBaixoResponse(
                produto.getId(),
                produto.getSku(),
                produto.getNome(),
                produto.getUnidadeMedida(),
                produto.getEstoqueAtual(),
                produto.getEstoqueMinimo(),
                produto.getEstoqueMinimo().subtract(produto.getEstoqueAtual()));
    }
}
