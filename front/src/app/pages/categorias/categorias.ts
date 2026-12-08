import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../api.service';
import { Categoria } from '../../models';
import { Avisos, mensagemDeErro } from '../../shared/avisos';
import { Icone } from '../../shared/icone';

/** Página /categorias (só admin): criar, renomear e excluir (só categorias sem produtos). */
@Component({
  selector: 'app-categorias',
  imports: [FormsModule, Icone],
  templateUrl: './categorias.html',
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
    .linha.selecionada {
      outline: 2px solid var(--destaque-forte);
    }
    .linha .acoes {
      flex: none;
    }
  `,
})
export class Categorias {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(Avisos);

  protected readonly categorias = signal<Categoria[]>([]);
  protected readonly editandoId = signal<number | null>(null);
  protected readonly erro = signal('');
  protected form = { nome: '', descricao: '' };

  constructor() {
    this.carregar();
  }

  protected editar(categoria: Categoria): void {
    this.editandoId.set(categoria.id);
    this.form = { nome: categoria.nome, descricao: categoria.descricao ?? '' };
    this.erro.set('');
  }

  protected cancelar(): void {
    this.editandoId.set(null);
    this.form = { nome: '', descricao: '' };
    this.erro.set('');
  }

  protected salvar(): void {
    const id = this.editandoId() ?? undefined;
    this.api.salvarCategoria(this.form, id).subscribe({
      next: (categoria) => {
        this.avisos.ok(
          id ? `Categoria ${categoria.nome} atualizada.` : `Categoria ${categoria.nome} criada.`,
        );
        this.cancelar();
        this.carregar();
      },
      error: (erro) => this.erro.set(mensagemDeErro(erro)),
    });
  }

  protected excluir(categoria: Categoria): void {
    if (!confirm(`Excluir a categoria ${categoria.nome}?`)) return;
    this.api.excluirCategoria(categoria.id).subscribe({
      next: () => {
        this.avisos.ok(`Categoria ${categoria.nome} excluída.`);
        this.carregar();
      },
      error: (erro) => this.avisos.erro(erro),
    });
  }

  private carregar(): void {
    this.api.listarCategorias().subscribe({
      next: (categorias) => this.categorias.set(categorias),
      error: (erro) => this.avisos.erro(erro),
    });
  }
}
