package br.com.kardex.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Relógio parado em 07/12/2026, 10h (São Paulo). Os dados iniciais são criados
 * relativos a "hoje", então com ele o estoque, os lotes vencidos e os relatórios
 * são sempre os mesmos, em qualquer dia em que os testes rodem.
 */
@TestConfiguration
public class RelogioDeTeste {

    public static final Instant AGORA = Instant.parse("2026-12-07T13:00:00Z");

    @Bean
    @Primary
    public Clock relogioFixo() {
        return Clock.fixed(AGORA, ZoneId.of("America/Sao_Paulo"));
    }
}
