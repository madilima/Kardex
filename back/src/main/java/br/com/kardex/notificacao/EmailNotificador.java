package br.com.kardex.notificacao;

import br.com.kardex.config.AlertasProperties;
import br.com.kardex.controller.response.AlertasResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Manda os alertas por e-mail. Só existe quando app.alertas.email.ativo=true.
 * No Docker, o Mailpit recebe os e-mails: veja em http://localhost:8025.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.alertas.email.ativo", havingValue = "true")
public class EmailNotificador implements Notificador {

    private final JavaMailSender mailSender;
    private final AlertasProperties propriedades;

    @Override
    public void enviar(AlertasResponse alertas) {
        AlertasProperties.Email email = propriedades.email();

        SimpleMailMessage mensagem = new SimpleMailMessage();
        mensagem.setFrom(email.remetente());
        mensagem.setTo(email.destinatarios().toArray(String[]::new));
        mensagem.setSubject(MensagemDeAlerta.assunto(alertas));
        mensagem.setText(MensagemDeAlerta.texto(alertas));

        mailSender.send(mensagem);
        log.info("Alertas enviados por e-mail para {}", email.destinatarios());
    }
}
