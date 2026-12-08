package br.com.kardex.mapper;

import br.com.kardex.controller.response.MovimentacaoResponse;
import br.com.kardex.controller.response.OperacaoResponse;
import br.com.kardex.domain.Movimentacao;
import br.com.kardex.domain.Produto;

import java.math.BigDecimal;
import java.util.List;

public final class MovimentacaoMapper {

    private MovimentacaoMapper() {
    }

    public static MovimentacaoResponse toResponse(Movimentacao movimentacao) {
        Produto produto = movimentacao.getProduto();
        return new MovimentacaoResponse(
                movimentacao.getId(),
                movimentacao.getCodigoOperacao(),
                movimentacao.getDataHora(),
                movimentacao.getTipo(),
                produto.getId(),
                produto.getSku(),
                produto.getNome(),
                movimentacao.getLote().getId(),
                movimentacao.getLote().getCodigo(),
                movimentacao.getQuantidade(),
                movimentacao.getSaldoLoteApos(),
                movimentacao.getEstoqueProdutoApos(),
                movimentacao.getCustoUnitario(),
                movimentacao.getMotivo(),
                movimentacao.getUsuario());
    }

    /** Junta as movimentações de uma operação (todas do mesmo produto e com o mesmo código). */
    public static OperacaoResponse toOperacao(List<Movimentacao> movimentacoes) {
        Movimentacao primeira = movimentacoes.get(0);
        Produto produto = primeira.getProduto();
        BigDecimal quantidade = movimentacoes.stream()
                .map(Movimentacao::getQuantidade)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new OperacaoResponse(
                primeira.getCodigoOperacao(),
                primeira.getTipo(),
                produto.getId(),
                produto.getSku(),
                quantidade,
                produto.getEstoqueAtual(),
                movimentacoes.stream().map(MovimentacaoMapper::toResponse).toList());
    }
}
