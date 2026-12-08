package br.com.kardex.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Liga os métodos com @Scheduled. Hoje só existe um: a verificação diária
 * de alertas (service/VerificadorDeAlertas).
 */
@Configuration
@EnableScheduling
public class AgendamentoConfig {
}
