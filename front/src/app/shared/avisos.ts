import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, signal } from '@angular/core';

export interface Aviso {
  id: number;
  tipo: 'ok' | 'erro';
  texto: string;
}

/**
 * Mensagens rápidas (toasts) no canto da tela, para qualquer página.
 * Somem sozinhas depois de alguns segundos. Quem desenha é o layout (shell.ts).
 */
@Injectable({ providedIn: 'root' })
export class Avisos {
  readonly lista = signal<Aviso[]>([]);
  private proximo = 1;

  ok(texto: string): void {
    this.mostrar('ok', texto);
  }

  /** Aceita o erro da API, que responde no formato { "mensagem": "..." }. */
  erro(erro: HttpErrorResponse | string): void {
    this.mostrar('erro', typeof erro === 'string' ? erro : mensagemDeErro(erro));
  }

  fechar(id: number): void {
    this.lista.update((lista) => lista.filter((aviso) => aviso.id !== id));
  }

  private mostrar(tipo: Aviso['tipo'], texto: string): void {
    const id = this.proximo++;
    this.lista.update((lista) => [...lista.slice(-2), { id, tipo, texto }]);
    setTimeout(() => this.fechar(id), tipo === 'erro' ? 6000 : 3500);
  }
}

/** A mensagem que a API mandou, ou um texto para quando ela nem respondeu. */
export function mensagemDeErro(erro: HttpErrorResponse): string {
  if (erro.status === 0) {
    return 'Não foi possível falar com a API. Ela está rodando em localhost:8080?';
  }
  return erro.error?.mensagem ?? `Erro ${erro.status} na API`;
}
