package br.com.kardex.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Locale;

/**
 * Quem usa o sistema. A senha nunca é guardada como texto: o service recebe a
 * senha digitada e guarda só o hash BCrypt dela.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;

    // Sempre em minúsculas: "Admin" e "admin" são o mesmo login.
    private String login;

    private String senha;

    @Enumerated(EnumType.STRING)
    private Perfil perfil;

    private boolean ativo;

    public Usuario(String nome, String login, String senhaCriptografada, Perfil perfil) {
        this.nome = nome.trim();
        this.login = normalizarLogin(login);
        this.senha = senhaCriptografada;
        this.perfil = perfil;
        this.ativo = true;
    }

    public static String normalizarLogin(String login) {
        return login.trim().toLowerCase(Locale.ROOT);
    }

    public void inativar() {
        this.ativo = false;
    }

    public void reativar() {
        this.ativo = true;
    }
}
