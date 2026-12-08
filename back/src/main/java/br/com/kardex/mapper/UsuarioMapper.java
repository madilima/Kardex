package br.com.kardex.mapper;

import br.com.kardex.controller.response.UsuarioResponse;
import br.com.kardex.domain.Usuario;

public final class UsuarioMapper {

    private UsuarioMapper() {
    }

    public static UsuarioResponse toResponse(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNome(), usuario.getLogin(), usuario.getPerfil(),
                usuario.isAtivo());
    }
}
