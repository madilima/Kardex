package br.com.kardex.config;

import br.com.kardex.security.RespostasDeSeguranca;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Login e permissões (RBAC: controle de acesso por perfil).
 *
 * - Login por HTTP Basic: cada requisição manda usuário e senha no cabeçalho
 *   Authorization. Não há sessão nem token para guardar.
 * - Todas as regras de acesso ficam aqui, numa tabela só, em vez de anotações
 *   espalhadas pelos controllers. A primeira regra que combinar vale.
 */
@Configuration
public class SecurityConfig {

    private static final String ADMIN = "ADMIN";
    private static final String OPERADOR = "OPERADOR";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, RespostasDeSeguranca respostas)
            throws Exception {
        return http
                // CSRF protege sessões de navegador com cookie. Esta API não usa cookie nem sessão.
                .csrf(AbstractHttpConfigurer::disable)
                // Libera o front (outra origem: localhost:4200). Usa o bean corsConfigurationSource abaixo.
                .cors(Customizer.withDefaults())
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(basic -> basic.authenticationEntryPoint(respostas))
                .exceptionHandling(erros -> erros
                        .authenticationEntryPoint(respostas)
                        .accessDeniedHandler(respostas))
                .authorizeHttpRequests(regras -> regras
                        // Página de erro padrão do Spring (ex.: rota que não existe).
                        .requestMatchers("/error").permitAll()

                        // Operador e admin: registrar entradas e saídas...
                        .requestMatchers(HttpMethod.POST, "/movimentacoes/entradas", "/movimentacoes/saidas")
                        .hasAnyRole(ADMIN, OPERADOR)
                        // ...e consultar o estoque.
                        .requestMatchers(HttpMethod.GET, "/categorias/**", "/produtos/**", "/movimentacoes/**",
                                "/alertas", "/painel", "/usuarios/eu")
                        .hasAnyRole(ADMIN, OPERADOR)

                        // Todo o resto é só do admin: cadastros, perdas, ajustes, relatórios,
                        // usuários e rodar a verificação de alertas na hora.
                        .anyRequest().hasRole(ADMIN))
                .build();
    }

    /**
     * Quem pode chamar a API pelo navegador (CORS). A origem vem do application.yaml.
     * Content-Disposition fica visível para o front ler o nome dos relatórios baixados.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.origens-permitidas}") List<String> origens) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(origens);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Requested-With"));
        cors.setExposedHeaders(List.of("Content-Disposition"));

        UrlBasedCorsConfigurationSource fonte = new UrlBasedCorsConfigurationSource();
        fonte.registerCorsConfiguration("/**", cors);
        return fonte;
    }

    /** As senhas são guardadas como hash BCrypt (com "sal" aleatório): nunca em texto. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
