package br.com.kardex.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Quem fez a operação e quando. Vai para cada linha do histórico de movimentações. */
public record Responsavel(String usuario, LocalDateTime dataHora) {

    public LocalDate hoje() {
        return dataHora.toLocalDate();
    }
}
