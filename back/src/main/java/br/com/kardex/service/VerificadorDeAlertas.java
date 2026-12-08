package br.com.kardex.service;

import br.com.kardex.controller.response.AlertasResponse;
import br.com.kardex.notificacao.Notificador;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Rotina diária de alertas: calcula os alertas e manda para todos os
 * notificadores ativos (log sempre; e-mail quando app.alertas.email.ativo=true).
 *
 * O Spring injeta na lista todos os beans que implementam Notificador: para
 * mandar também por Slack, por exemplo, basta criar mais uma implementação.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VerificadorDeAlertas {

    private final AlertaService alertaService;
    private final List<Notificador> notificadores;

    /** Horário em app.alertas.cron (padrão: todo dia às 7h), no fuso da aplicação. */
    @Scheduled(cron = "${app.alertas.cron}", zone = "${app.fuso-horario}")
    public void verificarTodoDia() {
        verificar();
    }

    /** Também chamado por POST /alertas/verificar, para rodar a rotina na hora. */
    public AlertasResponse verificar() {
        AlertasResponse alertas = alertaService.consultar();
        if (alertas.total() == 0) {
            log.info("Verificação de alertas: nenhum alerta hoje");
            return alertas;
        }

        // Um notificador com problema (ex.: servidor de e-mail fora do ar) não impede os outros.
        for (Notificador notificador : notificadores) {
            try {
                notificador.enviar(alertas);
            } catch (RuntimeException e) {
                log.error("Falha ao enviar os alertas por {}", notificador.getClass().getSimpleName(), e);
            }
        }
        return alertas;
    }
}
