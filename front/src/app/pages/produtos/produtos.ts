import { CurrencyPipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService } from '../../api.service';
import { Categoria, Produto, ProdutoForm, UNIDADES } from '../../models';
import { Sessao } from '../../sessao';
import { Avisos, mensagemDeErro } from '../../shared/avisos';
import { Icone } from '../../shared/icone';
import { Modal } from '../../shared/modal';
import { QtdPipe } from '../../shared/rotulos';

/** Página /produtos: catálogo com filtros e, para o admin, o cadastro de produtos. */
@Component({
  selector: 'app-produtos',
  imports: [CurrencyPipe, FormsModule, Icone, Modal, QtdPipe],
  templateUrl: './produtos.html',
  styles: `
    .filtros {
      display: flex;
      gap: 10px;
      flex-wrap: wrap;
      align-items: center;
      margin-bottom: 18px;
    }
    .filtros .busca {
      flex: 1;
      min-width: 220px;
    }
    .filtros select {
      width: 200px;
      border-radius: 999px;
    }
    .estoque {
      display: flex;
      flex-direction: column;
      gap: 6px;
      min-width: 140px;
    }
    .estoque span {
      font-weight: 600;
    }
    .formulario {
      display: flex;
      flex-direction: column;
      gap: 16px;
    }
    .rodape {
      display: flex;
      justify-content: flex-end;
      gap: 8px;
    }
  `,
})
export class Produtos {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(Avisos);
  private readonly router = inject(Router);
  protected readonly sessao = inject(Sessao);

  /** Vêm da URL: /produtos?busca=leite&abaixoDoMinimo=true (a busca do topo usa isso). */
  readonly busca = input<string>();
  readonly abaixoDoMinimo = input<string>();

  protected readonly produtos = signal<Produto[]>([]);
  protected readonly categorias = signal<Categoria[]>([]);
  protected readonly carregando = signal(true);
  protected readonly cadastrando = signal(false);
  protected readonly erroCadastro = signal('');

  protected filtro = {
    busca: '',
    categoriaId: null as number | null,
    abaixoDoMinimo: false,
    incluirInativos: false,
  };
  protected novo: ProdutoForm = this.produtoVazio();
  protected readonly unidades = UNIDADES;

  protected readonly resumo = computed(() => {
    const produtos = this.produtos();
    return { total: produtos.length, baixos: produtos.filter((p) => p.abaixoDoMinimo).length };
  });

  constructor() {
    this.api.listarCategorias().subscribe((categorias) => this.categorias.set(categorias));

    // A busca do topo pode mudar a URL com a página já aberta: recarrega quando ela muda.
    effect(() => {
      this.filtro.busca = this.busca() ?? '';
      this.filtro.abaixoDoMinimo = this.abaixoDoMinimo() === 'true';
      untracked(() => this.carregar());
    });
  }

  protected carregar(): void {
    this.carregando.set(true);
    this.api.listarProdutos(this.filtro).subscribe({
      next: (produtos) => {
        this.produtos.set(produtos);
        this.carregando.set(false);
      },
      error: (erro) => {
        this.carregando.set(false);
        this.avisos.erro(erro);
      },
    });
  }

  protected alternarAbaixoDoMinimo(): void {
    this.filtro.abaixoDoMinimo = !this.filtro.abaixoDoMinimo;
    this.carregar();
  }

  protected abrir(produto: Produto): void {
    this.router.navigate(['/produtos', produto.id]);
  }

  /** Largura da barrinha: estoque em relação a 2× o mínimo (o mínimo fica no meio da barra). */
  protected nivel(produto: Produto): number {
    const referencia =
      produto.estoqueMinimo > 0 ? produto.estoqueMinimo * 2 : produto.estoqueAtual || 1;
    return Math.min(100, (produto.estoqueAtual / referencia) * 100);
  }

  protected cadastrar(): void {
    this.erroCadastro.set('');
    this.api.cadastrarProduto(this.novo).subscribe({
      next: (produto) => {
        this.avisos.ok(`Produto ${produto.sku} cadastrado. Agora registre a primeira entrada.`);
        this.cadastrando.set(false);
        this.novo = this.produtoVazio();
        this.router.navigate(['/produtos', produto.id]);
      },
      error: (erro) => this.erroCadastro.set(mensagemDeErro(erro)),
    });
  }

  private produtoVazio(): ProdutoForm {
    return {
      sku: '',
      nome: '',
      descricao: '',
      categoriaId: null,
      unidadeMedida: 'UN',
      precoCusto: null,
      precoVenda: null,
      estoqueMinimo: 0,
      perecivel: true,
    };
  }
}
