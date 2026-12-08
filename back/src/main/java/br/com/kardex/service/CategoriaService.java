package br.com.kardex.service;

import br.com.kardex.controller.request.CategoriaRequest;
import br.com.kardex.controller.response.CategoriaResponse;
import br.com.kardex.domain.Categoria;
import br.com.kardex.exception.ConflitoException;
import br.com.kardex.exception.RecursoNaoEncontradoException;
import br.com.kardex.exception.RegraNegocioException;
import br.com.kardex.mapper.CategoriaMapper;
import br.com.kardex.repository.CategoriaRepository;
import br.com.kardex.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProdutoRepository produtoRepository;

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar() {
        return categoriaRepository.findAllByOrderByNome().stream()
                .map(CategoriaMapper::toResponse)
                .toList();
    }

    @Transactional
    public CategoriaResponse criar(CategoriaRequest request) {
        if (categoriaRepository.existsByNomeIgnoreCase(request.nome().trim())) {
            throw new ConflitoException("Já existe a categoria " + request.nome().trim());
        }
        return CategoriaMapper.toResponse(categoriaRepository.save(new Categoria(request.nome(), request.descricao())));
    }

    @Transactional
    public CategoriaResponse alterar(Long id, CategoriaRequest request) {
        Categoria categoria = buscar(id);
        if (categoriaRepository.existsByNomeIgnoreCaseAndIdNot(request.nome().trim(), id)) {
            throw new ConflitoException("Já existe a categoria " + request.nome().trim());
        }
        categoria.alterar(request.nome(), request.descricao());
        return CategoriaMapper.toResponse(categoria);
    }

    /** Só exclui categoria vazia, para nenhum produto ficar sem categoria. */
    @Transactional
    public void excluir(Long id) {
        Categoria categoria = buscar(id);
        if (produtoRepository.existsByCategoriaId(id)) {
            throw new RegraNegocioException("A categoria tem produtos: mova-os para outra categoria antes de excluí-la");
        }
        categoriaRepository.delete(categoria);
    }

    @Transactional(readOnly = true)
    public Categoria buscar(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada"));
    }
}
