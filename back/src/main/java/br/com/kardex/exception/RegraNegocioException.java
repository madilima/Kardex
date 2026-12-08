package br.com.kardex.exception;

/**
 * A requisição está bem formada, mas uma regra do estoque impede a operação
 * (ex.: estoque insuficiente, lote vencido, fração em produto vendido por unidade).
 * Vira HTTP 422.
 */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
