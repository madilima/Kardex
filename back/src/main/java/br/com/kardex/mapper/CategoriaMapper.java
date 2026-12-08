package br.com.kardex.mapper;

import br.com.kardex.controller.response.CategoriaResponse;
import br.com.kardex.domain.Categoria;

public final class CategoriaMapper {

    private CategoriaMapper() {
    }

    public static CategoriaResponse toResponse(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNome(), categoria.getDescricao());
    }
}
