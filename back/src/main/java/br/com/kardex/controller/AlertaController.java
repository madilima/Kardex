package br.com.kardex.controller;

import br.com.kardex.controller.response.AlertasResponse;
import br.com.kardex.service.AlertaService;
import br.com.kardex.service.VerificadorDeAlertas;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/alertas")
@RequiredArgsConstructor
public class AlertaController {

    private final AlertaService alertaService;
    private final VerificadorDeAlertas verificadorDeAlertas;

    /** Só consulta: não envia nada. */
    @GetMapping
    public AlertasResponse consultar() {
        return alertaService.consultar();
    }

    /** Roda a rotina diária agora (consulta e envia pelos notificadores). Útil para testar o e-mail. */
    @PostMapping("/verificar")
    public AlertasResponse verificarAgora() {
        return verificadorDeAlertas.verificar();
    }
}
