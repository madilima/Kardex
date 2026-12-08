package br.com.kardex.controller.response;

/** Formato padrão de erro da API: { "mensagem": "Estoque insuficiente. Disponível: 4 un" } */
public record ErroResponse(String mensagem) {
}
