package br.com.kardex.mapper;

import br.com.kardex.controller.response.LoteAlertaResponse;
import br.com.kardex.controller.response.LoteResponse;
import br.com.kardex.domain.Lote;
import br.com.kardex.domain.Produto;

import java.time.LocalDate;

public final class LoteMapper {

    private LoteMapper() {
    }

    /** A situação (vencido, vence em breve...) depende do dia: por isso recebe "hoje". */
    public static LoteResponse toResponse(Lote lote, LocalDate hoje, int diasDeAntecedencia) {
        return new LoteResponse(
                lote.getId(),
                lote.getCodigo(),
                lote.getValidade(),
                lote.situacao(hoje, diasDeAntecedencia),
                lote.diasParaVencer(hoje),
                lote.getDataEntrada(),
                lote.getQuantidadeInicial(),
                lote.getSaldo(),
                lote.getCustoUnitario(),
                lote.valorEmEstoque());
    }

    public static LoteAlertaResponse toAlerta(Lote lote, LocalDate hoje) {
        Produto produto = lote.getProduto();
        return new LoteAlertaResponse(
                lote.getId(),
                produto.getId(),
                produto.getSku(),
                produto.getNome(),
                lote.getCodigo(),
                lote.getValidade(),
                lote.diasParaVencer(hoje),
                lote.getSaldo(),
                produto.getUnidadeMedida(),
                lote.valorEmEstoque());
    }
}
