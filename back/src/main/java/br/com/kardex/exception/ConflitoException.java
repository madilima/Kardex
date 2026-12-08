package br.com.kardex.exception;

/** O dado enviado conflita com um já existente (SKU, login, código de lote repetidos). Vira HTTP 409. */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
