import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, Observable, of, tap, throwError } from 'rxjs';
import { ApiService } from './api.service';
import { Usuario } from './models';

const CHAVE = 'kardex-sessao';

/** "admin" + "admin123" -> "Basic YWRtaW46YWRtaW4xMjM=" (em UTF-8, para aceitar acentos na senha). */
function basic(login: string, senha: string): string {
  const bytes = new TextEncoder().encode(`${login}:${senha}`);
  return 'Basic ' + btoa(String.fromCharCode(...bytes));
}

/**
 * Quem está logado. A API usa HTTP Basic: não há token, o usuário e a senha vão
 * em cada requisição (o interceptor abaixo coloca o cabeçalho). Ficam no
 * sessionStorage, que some quando a aba é fechada.
 */
@Injectable({ providedIn: 'root' })
export class Sessao {
  private readonly api = inject(ApiService);

  readonly usuario = signal<Usuario | null>(null);
  readonly admin = computed(() => this.usuario()?.perfil === 'ADMIN');

  private autorizacao: string | null = this.lerSalvo();

  get cabecalho(): string | null {
    return this.autorizacao;
  }

  /** Confere usuário e senha chamando GET /usuarios/eu. */
  entrar(login: string, senha: string): Observable<Usuario> {
    const autorizacao = basic(login.trim(), senha);
    return this.api.eu(autorizacao).pipe(
      tap((usuario) => {
        this.autorizacao = autorizacao;
        this.usuario.set(usuario);
        this.salvar(autorizacao);
      }),
    );
  }

  /** Ao recarregar a página: refaz o login com o que ficou salvo na aba. */
  restaurar(): Observable<boolean> {
    if (this.usuario()) return of(true);
    if (!this.autorizacao) return of(false);
    return this.api.eu().pipe(
      tap((usuario) => this.usuario.set(usuario)),
      map(() => true),
      catchError(() => {
        this.sair();
        return of(false);
      }),
    );
  }

  sair(): void {
    this.autorizacao = null;
    this.usuario.set(null);
    try {
      sessionStorage.removeItem(CHAVE);
    } catch {
      // armazenamento bloqueado: nada a apagar
    }
  }

  private salvar(autorizacao: string): void {
    try {
      sessionStorage.setItem(CHAVE, autorizacao);
    } catch {
      // navegação privada ou armazenamento bloqueado: o login vale até recarregar a página
    }
  }

  private lerSalvo(): string | null {
    try {
      return sessionStorage.getItem(CHAVE);
    } catch {
      return null;
    }
  }
}

/**
 * Coloca o login em toda requisição e avisa a API que é o front (X-Requested-With):
 * assim um 401 não abre a janelinha de login do navegador. Se a API responder 401
 * (senha trocada, usuário inativado), volta para a tela de login.
 */
export const autenticacaoInterceptor: HttpInterceptorFn = (req, next) => {
  const sessao = inject(Sessao);
  const router = inject(Router);

  let headers = req.headers.set('X-Requested-With', 'XMLHttpRequest');
  if (!headers.has('Authorization') && sessao.cabecalho) {
    headers = headers.set('Authorization', sessao.cabecalho);
  }

  return next(req.clone({ headers })).pipe(
    catchError((erro: HttpErrorResponse) => {
      if (erro.status === 401 && sessao.usuario() && !req.url.endsWith('/usuarios/eu')) {
        sessao.sair();
        router.navigate(['/login'], { queryParams: { expirou: 1 } });
      }
      return throwError(() => erro);
    }),
  );
};

/** Só entra logado. */
export const logado: CanActivateFn = () => {
  const router = inject(Router);
  return inject(Sessao)
    .restaurar()
    .pipe(map((ok) => ok || router.parseUrl('/login')));
};

/** Só o admin (o resto volta para o painel). A API confere de novo: isto só esconde a tela. */
export const soAdmin: CanActivateFn = () => {
  const sessao = inject(Sessao);
  const router = inject(Router);
  return sessao
    .restaurar()
    .pipe(
      map((ok) => (ok ? sessao.admin() || router.parseUrl('/painel') : router.parseUrl('/login'))),
    );
};
