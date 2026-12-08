package br.com.kardex.controller.response;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Situação do estoque num momento: o que está abaixo do mínimo, o que vence
 * em até {@code diasAntecedencia} dias e o que já venceu e ainda tem saldo.
 */
public record AlertasResponse(
        LocalDateTime geradoEm,
        int diasAntecedencia,
        int total,
        List<EstoqueBaixoResponse> estoqueBaixo,
        List<LoteAlertaResponse> vencendo,
        List<LoteAlertaResponse> vencidos
) {

    public static AlertasResponse de(LocalDateTime geradoEm, int diasAntecedencia, List<EstoqueBaixoResponse> estoqueBaixo,
                                     List<LoteAlertaResponse> vencendo, List<LoteAlertaResponse> vencidos) {
        int total = estoqueBaixo.size() + vencendo.size() + vencidos.size();
        return new AlertasResponse(geradoEm, diasAntecedencia, total, estoqueBaixo, vencendo, vencidos);
    }
}
