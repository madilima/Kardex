package br.com.kardex.handler;

import br.com.kardex.controller.response.ErroResponse;
import br.com.kardex.exception.ConflitoException;
import br.com.kardex.exception.RecursoNaoEncontradoException;
import br.com.kardex.exception.RegraNegocioException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

/**
 * Converte as exceções da aplicação em respostas HTTP com um formato único:
 *   { "mensagem": "Estoque insuficiente. Disponível: 4 un" }
 * Os erros de login (401) e de permissão (403) ficam em security/RespostasDeSeguranca.
 */
@RestControllerAdvice
public class ErroHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErroResponse tratarNaoEncontrado(RecursoNaoEncontradoException e) {
        return new ErroResponse(e.getMessage());
    }

    @ExceptionHandler(RegraNegocioException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ErroResponse tratarRegraNegocio(RegraNegocioException e) {
        return new ErroResponse(e.getMessage());
    }

    @ExceptionHandler(ConflitoException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroResponse tratarConflito(ConflitoException e) {
        return new ErroResponse(e.getMessage());
    }

    /** Falhas do @Valid no corpo: junta as mensagens de todos os campos inválidos. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroResponse tratarCamposInvalidos(MethodArgumentNotValidException e) {
        String mensagem = e.getBindingResult().getFieldErrors().stream()
                .map(erro -> erro.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return new ErroResponse(mensagem);
    }

    /** Falhas de validação em parâmetros de URL (ex.: ?tamanho=500). */
    @ExceptionHandler(HandlerMethodValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroResponse tratarParametrosInvalidos(HandlerMethodValidationException e) {
        String mensagem = e.getAllErrors().stream()
                .map(erro -> erro.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return new ErroResponse(mensagem);
    }

    /** JSON com sintaxe quebrada ou valor de enum que não existe (ex.: "unidadeMedida": "LITRO"). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroResponse tratarCorpoInvalido() {
        return new ErroResponse("Corpo da requisição inválido. Confira o JSON e os valores enviados");
    }

    /** Parâmetro de URL com tipo errado, ex.: /produtos/abc ou ?inicio=ontem. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroResponse tratarParametroInvalido(MethodArgumentTypeMismatchException e) {
        return new ErroResponse("Valor inválido para o parâmetro '" + e.getName() + "': " + e.getValue());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroResponse tratarParametroFaltando(MissingServletRequestParameterException e) {
        return new ErroResponse("O parâmetro '" + e.getParameterName() + "' é obrigatório");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErroResponse tratarRotaInexistente() {
        return new ErroResponse("Rota não encontrada");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public ErroResponse tratarMetodoNaoSuportado(HttpRequestMethodNotSupportedException e) {
        return new ErroResponse("Método " + e.getMethod() + " não é aceito nesta rota");
    }

    /** A trava do produto demorou demais (outra operação longa no mesmo produto). */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroResponse tratarConcorrencia() {
        return new ErroResponse("O produto está sendo movimentado por outra operação. Tente novamente");
    }

    /** Última barreira: uma restrição do banco (UNIQUE, CHECK, FOREIGN KEY...) foi violada. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroResponse tratarIntegridade() {
        return new ErroResponse("A operação viola uma restrição do banco de dados");
    }
}
