package br.com.kardex.controller;

import br.com.kardex.controller.request.UsuarioRequest;
import br.com.kardex.controller.response.UsuarioResponse;
import br.com.kardex.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    /** Quem está logado (qualquer perfil). Bom para conferir usuário e senha. */
    @GetMapping("/eu")
    public UsuarioResponse eu(Principal usuario) {
        return usuarioService.buscarPorLogin(usuario.getName());
    }

    @GetMapping
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse criar(@Valid @RequestBody UsuarioRequest request) {
        return usuarioService.criar(request);
    }

    @PatchMapping("/{id}/inativar")
    public UsuarioResponse inativar(@PathVariable Long id, Principal usuario) {
        return usuarioService.inativar(id, usuario.getName());
    }

    @PatchMapping("/{id}/reativar")
    public UsuarioResponse reativar(@PathVariable Long id) {
        return usuarioService.reativar(id);
    }
}
