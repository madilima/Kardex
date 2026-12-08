import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../api.service';
import { Categoria, Lote, Movimentacao, Pagina, ProdutoDetalhe as Detalhe } from '../../models';
import { Sessao } from '../../sessao';
import { Anel } from '../../shared/anel';
import { Avisos, mensagemDeErro } from '../../shared/avisos';
import { ContagemAlertas } from '../../shared/contagem-alertas';
import { diasAtras } from '../../shared/formatos';
import { FormMovimentacao, TipoFormulario } from '../../shared/form-movimentacao';
import { Icone } from '../../shared/icone';
import { Modal } from '../../shared/modal';
import { PrazoPipe, QtdPipe, SITUACOES, TIPOS } from '../../shared/rotulos';

/** Página /produtos/:id — o produto, os lotes na ordem de saída e o histórico dele. */
@Component({
  selector: 'app-produto',
  imports: [
    Anel,
    CurrencyPipe,
    DatePipe,
    DecimalPipe,
    FormMovimentacao,
    FormsModule,
    Icone,
    Modal,
    PrazoPipe,
    QtdPipe,
    RouterLink,
  ],
  templateUrl: './produto.html',
  styleUrl: './produto.css',
})
export class ProdutoDetalhe {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(Avisos);
  private readonly contagem = inject(ContagemAlertas);
  protected readonly sessao = inject(Sessao);

  /** O :id da rota (withComponentInputBinding). */
  readonly id = input.required<string>();

  protected readonly detalhe = signal<Detalhe | null>(null);
  protected readonly historico = signal<Pagina<Movimentacao> | null>(null);
  protected readonly categorias = signal<Categoria[]>([]);
  protected readonly pagina = signal(0);

  protected readonly formulario = signal<{ tipo: TipoFormulario; lote: Lote | null } | null>(null);
  protected readonly editando = signal(false);
  protected readonly erroEdicao = signal('');
  protected edicao = {
    nome: '',
    descricao: '',
    categoriaId: 0,
    precoCusto: 0,
    precoVenda: 0,
    estoqueMinimo: 0,
  };

  protected readonly tipos = TIPOS;
  protected readonly situacoes = SITUACOES;

  protected readonly produto = computed(() => this.detalhe()?.produto ?? null);
  protected readonly margem = computed(() => {
    const produto = this.produto();
    return produto && produto.precoVenda > 0
      ? ((produto.precoVenda - produto.precoCusto) / produto.precoVenda) * 100
      : 0;
  });

  constructor() {
    effect(() => {
      const id = Number(this.id());
      untracked(() => {
        this.pagina.set(0);
        this.carregar(id);
      });
    });
  }

  /** Lotes vencidos vêm primeiro na lista (venceram antes) mas não saem: a numeração começa depois deles. */
  protected readonly vencidosAntes = computed(
    () =>
      this.detalhe()?.lotesNaOrdemDeSaida.filter((lote) => lote.situacao === 'VENCIDO').length ?? 0,
  );

  protected percentualDoMinimo(): number {
    const produto = this.produto();
    if (!produto) return 0;
    return produto.estoqueMinimo > 0 ? (produto.estoqueAtual / produto.estoqueMinimo) * 100 : 100;
  }

  protected usado(lote: Lote): number {
    return lote.quantidadeInicial > 0 ? (lote.saldo / lote.quantidadeInicial) * 100 : 0;
  }

  protected abrirFormulario(tipo: TipoFormulario, lote: Lote | null = null): void {
    this.formulario.set({ tipo, lote });
  }

  protected concluir(): void {
    this.formulario.set(null);
    this.carregar(Number(this.id()));
    this.contagem.atualizar();
  }

  protected irParaPagina(pagina: number): void {
    this.pagina.set(pagina);
    this.carregarHistorico(Number(this.id()));
  }

  protected abrirEdicao(): void {
    const produto = this.produto()!;
    this.edicao = {
      nome: produto.nome,
      descricao: produto.descricao ?? '',
      categoriaId: produto.categoriaId,
      precoCusto: produto.precoCusto,
      precoVenda: produto.precoVenda,
      estoqueMinimo: produto.estoqueMinimo,
    };
    this.erroEdicao.set('');
    this.api.listarCategorias().subscribe((categorias) => this.categorias.set(categorias));
    this.editando.set(true);
  }

  protected salvarEdicao(): void {
    this.api.alterarProduto(this.produto()!.id, this.edicao).subscribe({
      next: () => {
        this.editando.set(false);
        this.avisos.ok('Produto atualizado.');
        this.carregar(Number(this.id()));
      },
      error: (erro) => this.erroEdicao.set(mensagemDeErro(erro)),
    });
  }

  protected alterarSituacao(): void {
    const produto = this.produto()!;
    this.api.alterarSituacaoProduto(produto.id, !produto.ativo).subscribe({
      next: (atualizado) => {
        this.avisos.ok(
          atualizado.ativo
            ? 'Produto reativado.'
            : 'Produto inativado. O histórico continua guardado.',
        );
        this.carregar(produto.id);
      },
      error: (erro) => this.avisos.erro(erro),
    });
  }

  private carregar(id: number): void {
    this.api.produto(id).subscribe({
      next: (detalhe) => this.detalhe.set(detalhe),
      error: (erro) => this.avisos.erro(erro),
    });
    this.carregarHistorico(id);
  }

  /** O último ano de movimentações do produto (o máximo que a API aceita num pedido). */
  private carregarHistorico(id: number): void {
    this.api
      .movimentacoes({ produtoId: id, inicio: diasAtras(365), pagina: this.pagina(), tamanho: 8 })
      .subscribe({
        next: (pagina) => this.historico.set(pagina),
        error: (erro) => this.avisos.erro(erro),
      });
  }
}
