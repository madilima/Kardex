import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Sessao } from '../../sessao';
import { mensagemDeErro } from '../../shared/avisos';
import { Icone } from '../../shared/icone';
import { Logo } from '../../shared/logo';

/** Tela de login. Os usuários de exemplo (dados iniciais da API) preenchem o formulário com um clique. */
@Component({
  selector: 'app-login',
  imports: [FormsModule, Icone, Logo],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  private readonly sessao = inject(Sessao);
  private readonly router = inject(Router);

  protected login = '';
  protected senha = '';
  protected readonly entrando = signal(false);
  protected readonly erro = signal(
    inject(ActivatedRoute).snapshot.queryParamMap.has('expirou')
      ? 'Sua sessão terminou. Entre de novo.'
      : '',
  );

  protected readonly exemplos = [
    {
      login: 'admin',
      senha: 'admin123',
      perfil: 'Administrador',
      descricao: 'cadastros, perdas, ajustes e relatórios',
    },
    {
      login: 'operador',
      senha: 'operador123',
      perfil: 'Operador',
      descricao: 'consulta, entradas e saídas',
    },
  ];

  protected usar(exemplo: { login: string; senha: string }): void {
    this.login = exemplo.login;
    this.senha = exemplo.senha;
    this.entrar();
  }

  protected entrar(): void {
    if (!this.login.trim() || !this.senha) {
      this.erro.set('Informe o usuário e a senha.');
      return;
    }
    this.entrando.set(true);
    this.erro.set('');
    this.sessao.entrar(this.login, this.senha).subscribe({
      next: () => this.router.navigate(['/painel']),
      error: (erro) => {
        this.entrando.set(false);
        this.erro.set(
          erro.status === 401
            ? (erro.error?.mensagem ?? 'Usuário ou senha inválidos')
            : mensagemDeErro(erro),
        );
      },
    });
  }
}
