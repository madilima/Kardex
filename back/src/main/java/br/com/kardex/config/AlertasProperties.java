package br.com.kardex.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Configurações "app.alertas" do application.yaml, num objeto só (em vez de
 * vários @Value espalhados).
 *
 * @param cron              quando a rotina diária roda
 * @param diasAntecedencia  lote "vence em breve" quando a validade está a até N dias
 */
@ConfigurationProperties(prefix = "app.alertas")
public record AlertasProperties(String cron, int diasAntecedencia, Email email) {

    public record Email(boolean ativo, String remetente, List<String> destinatarios) {
    }
}
