package br.com.kardex.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Respostas 401 e 403 no mesmo formato dos outros erros da API:
 * { "mensagem": "..." }. Sem isso, o Spring Security devolve o corpo vazio.
 */
@Component
public class RespostasDeSeguranca implements AuthenticationEntryPoint, AccessDeniedHandler {

    /** 401: não mandou usuário e senha, ou mandou errado. */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException excecao) throws IOException {
        String mensagem;
        if (excecao instanceof DisabledException) {
            mensagem = "Usuário inativo";
        } else if (excecao instanceof BadCredentialsException) {
            mensagem = "Usuário ou senha inválidos";
        } else {
            mensagem = "Faça login para acessar a API (HTTP Basic: usuário e senha)";
        }
        // Avisa o cliente (Postman, curl) que o login é por HTTP Basic. O front manda
        // X-Requested-With: XMLHttpRequest e não recebe o cabeçalho: senão o navegador
        // abriria a janelinha de login dele por cima da tela de login do sistema.
        if (!"XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            response.setHeader("WWW-Authenticate", "Basic realm=\"Kardex\"");
        }
        escrever(response, HttpStatus.UNAUTHORIZED, mensagem);
    }

    /** 403: está logado, mas o perfil não pode fazer isso (ex.: operador registrando perda). */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException excecao) throws IOException {
        escrever(response, HttpStatus.FORBIDDEN, "Seu perfil não tem permissão para esta operação");
    }

    private static void escrever(HttpServletResponse response, HttpStatus status, String mensagem) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"mensagem\":\"" + mensagem + "\"}");
    }
}
