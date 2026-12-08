package br.com.kardex.notificacao;

import br.com.kardex.controller.response.AlertasResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Sempre ativo: os alertas aparecem no log da aplicação como WARN. */
@Slf4j
@Component
public class LogNotificador implements Notificador {

    @Override
    public void enviar(AlertasResponse alertas) {
        log.warn("{}\n{}", MensagemDeAlerta.assunto(alertas), MensagemDeAlerta.texto(alertas));
    }
}
