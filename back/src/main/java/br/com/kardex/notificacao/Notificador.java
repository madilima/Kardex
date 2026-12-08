package br.com.kardex.notificacao;

import br.com.kardex.controller.response.AlertasResponse;

/** Um canal por onde os alertas diários são enviados (log, e-mail...). */
public interface Notificador {

    void enviar(AlertasResponse alertas);
}
