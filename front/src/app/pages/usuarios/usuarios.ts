import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../api.service';
import { Perfil, Usuario } from '../../models';
import { Sessao } from '../../sessao';
import { Avisos, mensagemDeErro } from '../../shared/avisos';
import { iniciais } from '../../shared/formatos';
import { Icone } from '../../shared/icone';

/** Página /usuarios (só admin). Usuários não são excluídos: o histórico guarda o login deles. */
@Component({
  selector: 'app-usuarios',
  imports: [FormsModule, Icone],
  templateUrl: './usuarios.html',
  styles: `
    .grade {
      grid-template-columns: minmax(0, 1.5fr) minmax(280px, 1fr);
      align-items: start;
    }
    @media (max-width: 900px) {
      .grade {
        grid-template-columns: 1fr;
      }
    }
    form {
      display: flex;
      flex-direction: column;
      gap: 14px;
    }
    .avatar {
      display: grid;
      place-items: center;
      flex: none;
      width: 40px;
      height: 40px;
      border-radius: 50%;
      background: var(--escuro);
      color: var(--destaque);
      font-size: 13px;
      font-weight: 700;
    }
    .linha.inativo {
      opacity: 0.6;
    }
    .perfis {
      display: flex;
      gap: 8px;
    }
    .perfil {
      flex: 1;
      flex-direction: row;
      align-items: center;
      gap: 8px;
      padding: 10px 12px;
      border: 1px solid var(--borda);
      border-radius: var(--raio-medio);
      cursor: pointer;
      color: var(--texto);
    }
    .perfil:has(input:checked) {
      border-color: var(--destaque-forte);
      background: var(--verde-fundo);
    }
  `,
})
export class Usuarios {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(Avisos);
  protected readonly sessao = inject(Sessao);

  protected readonly usuarios = signal<Usuario[]>([]);
  protected readonly erro = signal('');
  protected form = { nome: '', login: '', senha: '', perfil: 'OPERADOR' as Perfil };

  constructor() {
    this.carregar();
  }

  protected iniciais(nome: string): string {
    return iniciais(nome);
  }

  protected criar(): void {
    this.erro.set('');
    this.api.criarUsuario(this.form).subscribe({
      next: (usuario) => {
        this.avisos.ok(`Usuário ${usuario.login} criado.`);
        this.form = { nome: '', login: '', senha: '', perfil: 'OPERADOR' };
        this.carregar();
      },
      error: (erro) => this.erro.set(mensagemDeErro(erro)),
    });
  }

  protected alterarSituacao(usuario: Usuario): void {
    this.api.alterarSituacaoUsuario(usuario.id, !usuario.ativo).subscribe({
      next: (atualizado) => {
        this.avisos.ok(`${atualizado.login} ${atualizado.ativo ? 'reativado' : 'inativado'}.`);
        this.carregar();
      },
      error: (erro) => this.avisos.erro(erro),
    });
  }

  private carregar(): void {
    this.api.listarUsuarios().subscribe({
      next: (usuarios) => this.usuarios.set(usuarios),
      error: (erro) => this.avisos.erro(erro),
    });
  }
}
