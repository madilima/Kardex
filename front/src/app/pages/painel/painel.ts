import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../api.service';
import { Alertas, Movimentacao, Painel as DadosDoPainel } from '../../models';
import { Sessao } from '../../sessao';
import { Anel } from '../../shared/anel';
import { Avisos } from '../../shared/avisos';
import { ContagemAlertas } from '../../shared/contagem-alertas';
import { deIso, emReais } from '../../shared/formatos';
import { FormMovimentacao, TipoFormulario } from '../../shared/form-movimentacao';
import { Barra, GraficoBarras } from '../../shared/grafico-barras';
import { Icone } from '../../shared/icone';
import { PrazoPipe, QtdPipe, somaNoEstoque, TIPOS } from '../../shared/rotulos';

type Serie = 'saidas' | 'entradas' | 'perdas';

/** Página inicial: números do estoque, movimento dos últimos 30 dias, validades e estoque baixo. */
@Component({
  selector: 'app-painel',
  imports: [
    Anel,
    CurrencyPipe,
    DatePipe,
    DecimalPipe,
    FormMovimentacao,
    GraficoBarras,
    Icone,
    PrazoPipe,
    QtdPipe,
    RouterLink,
  ],
  templateUrl: './painel.html',
  styleUrl: './painel.css',
})
export class Painel {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(Avisos);
  private readonly contagem = inject(ContagemAlertas);
  protected readonly sessao = inject(Sessao);

  protected readonly dados = signal<DadosDoPainel | null>(null);
  protected readonly alertas = signal<Alertas | null>(null);
  protected readonly ultimas = signal<Movimentacao[]>([]);
  protected readonly serie = signal<Serie>('saidas');
  protected readonly formulario = signal<TipoFormulario | null>(null);

  protected readonly tipos = TIPOS;
  protected readonly hoje = new Date();
  protected readonly series: { valor: Serie; rotulo: string }[] = [
    { valor: 'saidas', rotulo: 'Saídas' },
    { valor: 'entradas', rotulo: 'Entradas' },
    { valor: 'perdas', rotulo: 'Perdas' },
  ];

  protected readonly primeiroNome = computed(() => this.sessao.usuario()?.nome.split(' ')[0] ?? '');

  protected readonly barras = computed<Barra[]>(() =>
    (this.dados()?.dias ?? []).map((dia) => {
      const data = deIso(dia.data);
      return {
        rotulo: String(data.getDate()).padStart(2, '0'),
        dica: data.toLocaleDateString('pt-BR', {
          weekday: 'short',
          day: '2-digit',
          month: '2-digit',
        }),
        valor: dia[this.serie()],
      };
    }),
  );

  protected readonly totalDaSerie = computed(() =>
    this.barras().reduce((soma, barra) => soma + barra.valor, 0),
  );

  /** Vencidos primeiro, depois os que vencem antes. */
  protected readonly validades = computed(() => {
    const alertas = this.alertas();
    return alertas ? [...alertas.vencidos, ...alertas.vencendo].slice(0, 5) : [];
  });

  constructor() {
    this.carregar();
  }

  protected percentualDoMinimo(atual: number, minimo: number): number {
    return minimo > 0 ? (atual / minimo) * 100 : 100;
  }

  protected entra(tipo: Movimentacao['tipo']): boolean {
    return somaNoEstoque(tipo);
  }

  protected reais(valor: number): string {
    return emReais(valor);
  }

  protected concluir(): void {
    this.formulario.set(null);
    this.carregar();
    this.contagem.atualizar();
  }

  private carregar(): void {
    forkJoin({
      painel: this.api.painel(),
      alertas: this.api.alertas(),
      ultimas: this.api.movimentacoes({ tamanho: 6 }),
    }).subscribe({
      next: ({ painel, alertas, ultimas }) => {
        this.dados.set(painel);
        this.alertas.set(alertas);
        this.ultimas.set(ultimas.conteudo);
      },
      error: (erro) => this.avisos.erro(erro),
    });
  }
}
