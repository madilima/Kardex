package br.com.kardex.service;

import br.com.kardex.exception.RegraNegocioException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Período de consulta (histórico e relatórios), com as duas datas inclusive.
 * Sem datas, vale os últimos 30 dias.
 */
public record Periodo(LocalDate inicio, LocalDate fim) {

    public static final int DIAS_PADRAO = 30;
    public static final int DIAS_MAXIMO = 366;

    public static Periodo de(LocalDate inicio, LocalDate fim, LocalDate hoje) {
        LocalDate ate = fim == null ? hoje : fim;
        LocalDate de = inicio == null ? ate.minusDays(DIAS_PADRAO - 1) : inicio;

        if (de.isAfter(ate)) {
            throw new RegraNegocioException("A data inicial deve ser anterior ou igual à final");
        }
        if (ChronoUnit.DAYS.between(de, ate) >= DIAS_MAXIMO) {
            throw new RegraNegocioException("O período pode ter no máximo " + DIAS_MAXIMO + " dias");
        }
        return new Periodo(de, ate);
    }

    /** 00:00 do primeiro dia. */
    public LocalDateTime comeco() {
        return inicio.atStartOfDay();
    }

    /** 00:00 do dia seguinte ao último: as consultas usam "data_hora < fimExclusivo". */
    public LocalDateTime fimExclusivo() {
        return fim.plusDays(1).atStartOfDay();
    }

    public long dias() {
        return ChronoUnit.DAYS.between(inicio, fim) + 1;
    }
}
