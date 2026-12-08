package br.com.kardex.domain;

import java.time.LocalDate;

/** Situação de um lote em relação à validade, num determinado dia. */
public enum SituacaoValidade {

    SEM_VALIDADE,
    DENTRO_DA_VALIDADE,
    VENCE_EM_BREVE,
    VENCIDO;

    /**
     * O lote vale até o dia da validade, inclusive: vence no dia seguinte.
     * "Em breve" é até {@code diasDeAntecedencia} dias antes da validade.
     */
    public static SituacaoValidade de(LocalDate validade, LocalDate hoje, int diasDeAntecedencia) {
        if (validade == null) {
            return SEM_VALIDADE;
        }
        if (validade.isBefore(hoje)) {
            return VENCIDO;
        }
        if (!validade.isAfter(hoje.plusDays(diasDeAntecedencia))) {
            return VENCE_EM_BREVE;
        }
        return DENTRO_DA_VALIDADE;
    }
}
