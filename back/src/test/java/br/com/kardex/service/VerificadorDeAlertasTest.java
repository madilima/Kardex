package br.com.kardex.service;

import br.com.kardex.controller.response.AlertasResponse;
import br.com.kardex.controller.response.EstoqueBaixoResponse;
import br.com.kardex.domain.UnidadeMedida;
import br.com.kardex.notificacao.Notificador;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class VerificadorDeAlertasTest {

    private final AlertaService alertaService = mock(AlertaService.class);
    private final Notificador log = mock(Notificador.class);
    private final Notificador email = mock(Notificador.class);
    private final VerificadorDeAlertas verificador = new VerificadorDeAlertas(alertaService, List.of(email, log));

    @Test
    void semAlertasNaoIncomodaNinguem() {
        when(alertaService.consultar()).thenReturn(alertas(List.of()));

        verificador.verificar();

        verifyNoInteractions(log, email);
    }

    @Test
    void comAlertasAvisaTodosOsNotificadoresMesmoSeUmFalhar() {
        AlertasResponse alertas = alertas(List.of(new EstoqueBaixoResponse(1L, "MER-CAFE-500", "Café", UnidadeMedida.PCT,
                BigDecimal.TEN, BigDecimal.valueOf(15), BigDecimal.valueOf(5))));
        when(alertaService.consultar()).thenReturn(alertas);
        doThrow(new IllegalStateException("SMTP fora do ar")).when(email).enviar(any());

        verificador.verificar();

        verify(email).enviar(alertas);
        verify(log).enviar(alertas); // o e-mail falhou, mas o log recebeu
    }

    private static AlertasResponse alertas(List<EstoqueBaixoResponse> estoqueBaixo) {
        return AlertasResponse.de(LocalDateTime.of(2026, 12, 7, 7, 0), 15, estoqueBaixo, List.of(), List.of());
    }
}
