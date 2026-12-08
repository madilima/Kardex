package br.com.kardex.domain;

/**
 * Perfis de acesso. As permissões de cada um ficam num lugar só:
 * config/SecurityConfig.java.
 */
public enum Perfil {
    /** Cadastra produtos, categorias e usuários, registra perdas e ajustes e vê os relatórios. */
    ADMIN,
    /** Consulta o estoque e registra entradas e saídas. */
    OPERADOR
}
