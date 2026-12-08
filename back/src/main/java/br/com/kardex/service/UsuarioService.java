package br.com.kardex.service;

import br.com.kardex.controller.request.UsuarioRequest;
import br.com.kardex.controller.response.UsuarioResponse;
import br.com.kardex.domain.Usuario;
import br.com.kardex.exception.ConflitoException;
import br.com.kardex.exception.RecursoNaoEncontradoException;
import br.com.kardex.exception.RegraNegocioException;
import br.com.kardex.mapper.UsuarioMapper;
import br.com.kardex.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Usuários não são excluídos (o histórico guarda o login deles): são inativados. */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAllByOrderByNome().stream()
                .map(UsuarioMapper::toResponse)
                .toList();
    }

    @Transactional
    public UsuarioResponse criar(UsuarioRequest request) {
        String login = Usuario.normalizarLogin(request.login());
        if (usuarioRepository.existsByLogin(login)) {
            throw new ConflitoException("O login " + login + " já está em uso");
        }
        Usuario usuario = new Usuario(request.nome(), login, passwordEncoder.encode(request.senha()), request.perfil());
        return UsuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorLogin(String login) {
        return usuarioRepository.findByLogin(Usuario.normalizarLogin(login))
                .map(UsuarioMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }

    /** Ninguém inativa a si mesmo: assim sempre sobra pelo menos um admin ativo. */
    @Transactional
    public UsuarioResponse inativar(Long id, String loginDeQuemPediu) {
        Usuario usuario = buscar(id);
        if (usuario.getLogin().equals(Usuario.normalizarLogin(loginDeQuemPediu))) {
            throw new RegraNegocioException("Você não pode inativar o seu próprio usuário");
        }
        usuario.inativar();
        return UsuarioMapper.toResponse(usuario);
    }

    @Transactional
    public UsuarioResponse reativar(Long id) {
        Usuario usuario = buscar(id);
        usuario.reativar();
        return UsuarioMapper.toResponse(usuario);
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }
}
