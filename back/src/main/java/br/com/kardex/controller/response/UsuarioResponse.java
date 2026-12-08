package br.com.kardex.controller.response;

import br.com.kardex.domain.Perfil;

/** Nunca devolve a senha, nem o hash dela. */
public record UsuarioResponse(Long id, String nome, String login, Perfil perfil, boolean ativo) {
}
