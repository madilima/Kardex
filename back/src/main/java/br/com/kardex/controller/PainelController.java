package br.com.kardex.controller;

import br.com.kardex.controller.response.PainelResponse;
import br.com.kardex.service.PainelService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/painel")
@RequiredArgsConstructor
public class PainelController {

    private final PainelService painelService;

    /** Totais, alertas e o movimento em R$ dos últimos 30 dias (tela inicial do front). */
    @GetMapping
    public PainelResponse resumo() {
        return painelService.resumo();
    }
}
