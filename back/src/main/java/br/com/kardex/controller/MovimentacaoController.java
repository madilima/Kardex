package br.com.kardex.controller;

import br.com.kardex.controller.request.AjusteRequest;
import br.com.kardex.controller.request.EntradaRequest;
import br.com.kardex.controller.request.PerdaRequest;
import br.com.kardex.controller.request.SaidaRequest;
import br.com.kardex.controller.response.MovimentacaoResponse;
import br.com.kardex.controller.response.OperacaoResponse;
import br.com.kardex.controller.response.PaginaResponse;
import br.com.kardex.domain.TipoMovimentacao;
import br.com.kardex.service.MovimentacaoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDate;

/**
 * Movimentações do estoque. O usuário responsável vem do login (Principal),
 * nunca do corpo da requisição: ninguém registra uma operação em nome de outro.
 */
@RestController
@RequestMapping("/movimentacoes")
@RequiredArgsConstructor
public class MovimentacaoController {

    private final MovimentacaoService movimentacaoService;

    @PostMapping("/entradas")
    @ResponseStatus(HttpStatus.CREATED)
    public OperacaoResponse registrarEntrada(@Valid @RequestBody EntradaRequest request, Principal usuario) {
        return movimentacaoService.registrarEntrada(request, usuario.getName());
    }

    @PostMapping("/saidas")
    @ResponseStatus(HttpStatus.CREATED)
    public OperacaoResponse registrarSaida(@Valid @RequestBody SaidaRequest request, Principal usuario) {
        return movimentacaoService.registrarSaida(request, usuario.getName());
    }

    @PostMapping("/perdas")
    @ResponseStatus(HttpStatus.CREATED)
    public OperacaoResponse registrarPerda(@Valid @RequestBody PerdaRequest request, Principal usuario) {
        return movimentacaoService.registrarPerda(request, usuario.getName());
    }

    @PostMapping("/ajustes")
    @ResponseStatus(HttpStatus.CREATED)
    public OperacaoResponse ajustar(@Valid @RequestBody AjusteRequest request, Principal usuario) {
        return movimentacaoService.ajustar(request, usuario.getName());
    }

    /** GET /movimentacoes?inicio=2026-11-01&fim=2026-11-30&produtoId=1&tipo=SAIDA&usuario=operador&pagina=0&tamanho=20 */
    @GetMapping
    public PaginaResponse<MovimentacaoResponse> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) Long produtoId,
            @RequestParam(required = false) TipoMovimentacao tipo,
            @RequestParam(required = false) String usuario,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "A página começa em 0") int pagina,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "O tamanho da página deve ser de 1 a 100")
            @Max(value = 100, message = "O tamanho da página deve ser de 1 a 100") int tamanho) {
        return movimentacaoService.listar(inicio, fim, produtoId, tipo, usuario, pagina, tamanho);
    }
}
