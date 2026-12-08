import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../api.service';
import { Movimentacao, Pagina, Produto, TipoMovimentacao } from '../../models';
import { Avisos } from '../../shared/avisos';
import { ContagemAlertas } from '../../shared/contagem-alertas';
import { diasAtras } from '../../shared/formatos';
import { FormMovimentacao, TipoFormulario } from '../../shared/form-movimentacao';
import { Icone } from '../../shared/icone';
import { somaNoEstoque, TIPOS } from '../../shared/rotulos';

/** Página /movimentacoes: o histórico (auditoria) com filtros, e atalhos para entrada e saída. */
@Component({
  selector: 'app-movimentacoes',
  imports: [DatePipe, FormMovimentacao, FormsModule, Icone, RouterLink],
  templateUrl: './movimentacoes.html',
  styles: `
    .filtros {
      display: grid;
      gap: 12px;
      grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
      align-items: end;
      margin-bottom: 14px;
    }
    .tipos {
      margin-bottom: 18px;
    }
    .produto-link {
      color: inherit;
      text-decoration: none;
    }
    .produto-link:hover .forte {
      text-decoration: underline;
    }
    .qtd {
      font-weight: 700;
    }
    .qtd.positiva {
      color: var(--verde);
    }
    .operacao {
      font-family: ui-monospace, monospace;
      font-size: 11px;
    }
    .motivo {
      max-width: 240px;
      overflow: hidden;
      text-overflow: ellipsis;
    }
  `,
})
export class Movimentacoes {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(Avisos);
  private readonly contagem = inject(ContagemAlertas);

  protected readonly pagina = signal<Pagina<Movimentacao> | null>(null);
  protected readonly produtos = signal<Produto[]>([]);
  protected readonly carregando = signal(false);
  protected readonly formulario = signal<TipoFormulario | null>(null);

  protected readonly tipos = TIPOS;
  protected readonly listaDeTipos = Object.keys(TIPOS) as TipoMovimentacao[];
  protected filtro = {
    inicio: diasAtras(29),
    fim: diasAtras(0),
    produtoId: null as number | null,
    tipo: null as TipoMovimentacao | null,
    usuario: '',
    pagina: 0,
    tamanho: 15,
  };

  constructor() {
    this.api
      .listarProdutos({ incluirInativos: true })
      .subscribe((produtos) => this.produtos.set(produtos));
    this.carregar();
  }

  protected escolherTipo(tipo: TipoMovimentacao | null): void {
    this.filtro.tipo = tipo;
    this.buscar();
  }

  /** Filtro novo: volta para a primeira página. */
  protected buscar(): void {
    this.filtro.pagina = 0;
    this.carregar();
  }

  protected irParaPagina(pagina: number): void {
    this.filtro.pagina = pagina;
    this.carregar();
  }

  protected entra(tipo: TipoMovimentacao): boolean {
    return somaNoEstoque(tipo);
  }

  protected concluir(): void {
    this.formulario.set(null);
    this.buscar();
    this.contagem.atualizar();
  }

  private carregar(): void {
    this.carregando.set(true);
    this.api.movimentacoes(this.filtro).subscribe({
      next: (pagina) => {
        this.pagina.set(pagina);
        this.carregando.set(false);
      },
      error: (erro) => {
        this.carregando.set(false);
        this.avisos.erro(erro);
      },
    });
  }
}
