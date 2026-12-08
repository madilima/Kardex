import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, OnInit, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { Lote, Operacao, Produto, ProdutoDetalhe, UNIDADES } from '../models';
import { Avisos, mensagemDeErro } from './avisos';
import { quantidade } from './formatos';
import { Modal } from './modal';
import { PrazoPipe, QtdPipe } from './rotulos';

export type TipoFormulario = 'entrada' | 'saida' | 'perda' | 'ajuste';

const TITULOS: Record<TipoFormulario, { titulo: string; subtitulo: string }> = {
  entrada: { titulo: 'Nova entrada', subtitulo: 'Mercadoria recebida: cria um lote novo.' },
  saida: {
    titulo: 'Nova saída',
    subtitulo: 'O sistema escolhe os lotes: vence primeiro, sai primeiro.',
  },
  perda: {
    titulo: 'Registrar perda',
    subtitulo: 'Mercadoria vencida, quebrada ou estragada deste lote.',
  },
  ajuste: {
    titulo: 'Ajuste de inventário',
    subtitulo: 'Informe quanto existe de fato na prateleira.',
  },
};

/**
 * Formulário (em modal) das quatro movimentações. Entrada e saída podem vir com o
 * produto já escolhido ou deixar escolher; perda e ajuste são sempre de um lote.
 * Na saída, mostra antes de confirmar quais lotes serão usados (prévia do FEFO).
 */
@Component({
  selector: 'app-form-movimentacao',
  imports: [DatePipe, FormsModule, Modal, PrazoPipe, QtdPipe],
  templateUrl: './form-movimentacao.html',
  styles: `
    form {
      display: flex;
      flex-direction: column;
      gap: 16px;
    }
    .rodape {
      display: flex;
      justify-content: flex-end;
      gap: 8px;
      margin-top: 4px;
    }
    .resumo {
      display: flex;
      gap: 16px;
      flex-wrap: wrap;
      padding: 12px 14px;
      border-radius: var(--raio-medio);
      background: var(--superficie-2);
      font-size: 13px;
    }
    .resumo strong {
      display: block;
      font-size: 15px;
    }
    .previa {
      display: flex;
      flex-direction: column;
      gap: 6px;
      margin: 0;
      padding: 0;
      list-style: none;
    }
    .previa li {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 8px 12px;
      border-radius: 12px;
      background: var(--superficie-2);
      font-size: 13px;
    }
    .previa li > span:nth-child(2) {
      flex: 1;
    }
    .previa b {
      font-variant-numeric: tabular-nums;
    }
    .ordem {
      flex: none;
      display: grid;
      place-items: center;
      width: 22px;
      height: 22px;
      border-radius: 50%;
      background: var(--destaque);
      color: var(--destaque-texto);
      font-size: 11px;
      font-weight: 700;
    }
  `,
})
export class FormMovimentacao implements OnInit {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(Avisos);

  readonly tipo = input.required<TipoFormulario>();
  /** Produto já escolhido (página do produto). Sem ele, o formulário mostra a lista. */
  readonly produto = input<Produto | null>(null);
  /** Lote da perda ou do ajuste. */
  readonly lote = input<Lote | null>(null);

  readonly concluido = output<Operacao>();
  readonly fechar = output<void>();

  protected readonly produtos = signal<Produto[]>([]);
  protected readonly detalhe = signal<ProdutoDetalhe | null>(null);
  protected readonly enviando = signal(false);
  protected readonly erro = signal('');

  protected produtoId: number | null = null;
  protected form = {
    codigoLote: '',
    validade: '',
    quantidade: null as number | null,
    custoUnitario: null as number | null,
    texto: '',
  };

  protected readonly textos = computed(() => TITULOS[this.tipo()]);

  protected readonly selecionado = computed(() => this.detalhe()?.produto ?? this.produto());

  /** Passo do campo de quantidade: 1 para un/cx/pct, 0,001 para kg/L/m. */
  protected readonly passo = computed(() => {
    const unidade = this.selecionado()?.unidadeMedida;
    return UNIDADES.find((u) => u.valor === unidade)?.fracionavel ? 0.001 : 1;
  });

  /** A mesma conta do back (Produto.darSaida), só para mostrar antes de confirmar. */
  protected readonly previa = signal<{ lote: Lote; quantidade: number }[]>([]);

  ngOnInit(): void {
    const produto = this.produto();
    const lote = this.lote();
    if (this.tipo() === 'ajuste' && lote) {
      this.form.quantidade = lote.saldo;
    }
    if (produto) {
      this.produtoId = produto.id;
      this.carregarDetalhe();
    } else if (!lote) {
      this.api.listarProdutos().subscribe({
        next: (produtos) => this.produtos.set(produtos),
        error: (erro) => this.erro.set(mensagemDeErro(erro)),
      });
    }
  }

  protected escolherProduto(id: number | null): void {
    this.produtoId = id;
    this.detalhe.set(null);
    this.previa.set([]);
    if (id) this.carregarDetalhe();
  }

  protected atualizarPrevia(): void {
    const detalhe = this.detalhe();
    let falta = this.form.quantidade ?? 0;
    const usados: { lote: Lote; quantidade: number }[] = [];
    for (const lote of detalhe?.lotesNaOrdemDeSaida ?? []) {
      if (falta <= 0) break;
      if (lote.situacao === 'VENCIDO') continue;
      const retirada = Math.min(falta, lote.saldo);
      usados.push({ lote, quantidade: retirada });
      falta = +(falta - retirada).toFixed(3);
    }
    this.previa.set(falta > 0 ? [] : usados);
  }

  protected diferencaDoAjuste(): number {
    return +((this.form.quantidade ?? 0) - (this.lote()?.saldo ?? 0)).toFixed(3);
  }

  protected qtd(valor: number): string {
    const unidade = this.selecionado()?.unidadeMedida;
    return unidade ? quantidade(valor, unidade) : String(valor);
  }

  protected enviar(): void {
    const requisicao = this.montarRequisicao();
    if (!requisicao) return;

    this.enviando.set(true);
    this.erro.set('');
    requisicao.subscribe({
      next: (operacao) => {
        this.enviando.set(false);
        this.avisos.ok(this.mensagemDeSucesso(operacao));
        this.concluido.emit(operacao);
      },
      error: (erro) => {
        this.enviando.set(false);
        this.erro.set(mensagemDeErro(erro));
      },
    });
  }

  private montarRequisicao(): Observable<Operacao> | null {
    const quantidade = this.form.quantidade;
    const lote = this.lote();
    switch (this.tipo()) {
      case 'entrada':
        if (!this.produtoId || !this.form.codigoLote.trim() || !quantidade) {
          return this.falta('Escolha o produto e informe o código do lote e a quantidade.');
        }
        return this.api.registrarEntrada({
          produtoId: this.produtoId,
          codigoLote: this.form.codigoLote,
          validade: this.form.validade || null,
          quantidade,
          custoUnitario: this.form.custoUnitario,
          observacao: this.form.texto,
        });
      case 'saida':
        if (!this.produtoId || !quantidade)
          return this.falta('Escolha o produto e informe a quantidade.');
        return this.api.registrarSaida({
          produtoId: this.produtoId,
          quantidade,
          observacao: this.form.texto,
        });
      case 'perda':
        if (!lote || !quantidade || !this.form.texto.trim())
          return this.falta('Informe a quantidade e o motivo.');
        return this.api.registrarPerda({ loteId: lote.id, quantidade, motivo: this.form.texto });
      case 'ajuste':
        if (!lote || quantidade == null || !this.form.texto.trim())
          return this.falta('Informe a contagem e o motivo.');
        return this.api.ajustar({ loteId: lote.id, contagem: quantidade, motivo: this.form.texto });
    }
  }

  private falta(mensagem: string): null {
    this.erro.set(mensagem);
    return null;
  }

  private mensagemDeSucesso(operacao: Operacao): string {
    const lotes =
      operacao.movimentacoes.length > 1 ? ` (${operacao.movimentacoes.length} lotes)` : '';
    const nomes = { entrada: 'Entrada', saida: 'Saída', perda: 'Perda', ajuste: 'Ajuste' };
    return `${nomes[this.tipo()]} registrada: ${this.qtd(operacao.quantidade)}${lotes}. Estoque: ${this.qtd(operacao.estoqueAtual)}.`;
  }

  private carregarDetalhe(): void {
    if (!this.produtoId) return;
    this.api.produto(this.produtoId).subscribe({
      next: (detalhe) => {
        this.detalhe.set(detalhe);
        this.atualizarPrevia();
      },
      error: (erro) => this.erro.set(mensagemDeErro(erro)),
    });
  }
}
