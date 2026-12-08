package br.com.kardex.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Agrupa produtos (Laticínios, Limpeza...). O nome é único. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;
    private String descricao;

    public Categoria(String nome, String descricao) {
        alterar(nome, descricao);
    }

    public void alterar(String nome, String descricao) {
        this.nome = nome.trim();
        this.descricao = descricao;
    }
}
