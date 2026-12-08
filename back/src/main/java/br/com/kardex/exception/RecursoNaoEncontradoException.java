package br.com.kardex.exception;

/** O recurso pedido (produto, lote, categoria, usuário) não existe. Vira HTTP 404. */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
