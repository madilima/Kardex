import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../api.service';
import { Balanco, Giro } from '../../models';
import { Avisos } from '../../shared/avisos';
import { diasAtras, emReais, salvarArquivo } from '../../shared/formatos';
import { Icone } from '../../shared/icone';
import { QtdPipe } from '../../shared/rotulos';

type Aba = 'giro' | 'balanco';

interface Degrau {
  rotulo: string;
  valor: number;
  inicio: number; // onde a barra começa, em % da escala
  largura: number; // em %
  tipo: 'total' | 'soma' | 'subtrai';
}

/** Página /relatorios (só admin): giro de estoque e balanço, na tela e para baixar em CSV ou PDF. */
@Component({
  selector: 'app-relatorios',
  imports: [CurrencyPipe, DatePipe, DecimalPipe, FormsModule, Icone, QtdPipe],
  templateUrl: './relatorios.html',
  styleUrl: './relatorios.css',
})
export class Relatorios {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(Avisos);

  protected readonly aba = signal<Aba>('giro');
  protected readonly giro = signal<Giro | null>(null);
  protected readonly balanco = signal<Balanco | null>(null);
  protected readonly baixando = signal('');

  protected readonly atalhos = [7, 30, 90];
  protected atalho: number | null = 30;
  protected periodo = { inicio: diasAtras(29), fim: diasAtras(0) };

  /** Produtos com giro, do que mais gira para o que menos gira (barras horizontais). */
  protected readonly ranking = computed(() => {
    const produtos = (this.giro()?.produtos ?? []).filter((p) => p.giro != null);
    const maior = Math.max(...produtos.map((p) => p.giro!), 0.01);
    return [...produtos]
      .sort((a, b) => b.giro! - a.giro!)
      .map((produto) => ({ produto, largura: (produto.giro! / maior) * 100 }));
  });

  /**
   * Cascata do balanço: estoque inicial, + entradas, − saídas, − perdas, ± ajustes, = final.
   * Cada degrau começa onde o anterior terminou.
   */
  protected readonly cascata = computed<Degrau[]>(() => {
    const total = this.balanco()?.total;
    if (!total) return [];
    const passos = [
      { rotulo: 'Estoque inicial', valor: total.estoqueInicial, tipo: 'total' as const },
      { rotulo: 'Entradas', valor: total.entradas, tipo: 'soma' as const },
      { rotulo: 'Saídas', valor: -total.saidas, tipo: 'subtrai' as const },
      { rotulo: 'Perdas', valor: -total.perdas, tipo: 'subtrai' as const },
      {
        rotulo: 'Ajustes',
        valor: total.ajustes,
        tipo: total.ajustes >= 0 ? ('soma' as const) : ('subtrai' as const),
      },
    ];
    let acumulado = 0;
    let maximo = 0;
    const pontos = passos.map((passo) => {
      const de = passo.tipo === 'total' ? 0 : acumulado;
      acumulado = passo.tipo === 'total' ? passo.valor : acumulado + passo.valor;
      maximo = Math.max(maximo, de, acumulado);
      return { ...passo, de, ate: acumulado };
    });
    pontos.push({
      rotulo: 'Estoque final',
      valor: total.estoqueFinal,
      tipo: 'total',
      de: 0,
      ate: total.estoqueFinal,
    });
    maximo = Math.max(maximo, total.estoqueFinal, 1);
    return pontos.map((ponto) => ({
      rotulo: ponto.rotulo,
      valor: ponto.valor,
      tipo: ponto.tipo,
      inicio: (Math.min(ponto.de, ponto.ate) / maximo) * 100,
      largura: Math.max((Math.abs(ponto.ate - ponto.de) / maximo) * 100, 0.6),
    }));
  });

  constructor() {
    this.carregar();
  }

  protected escolherAtalho(dias: number): void {
    this.atalho = dias;
    this.periodo = { inicio: diasAtras(dias - 1), fim: diasAtras(0) };
    this.carregar();
  }

  protected mudarDatas(): void {
    this.atalho = null;
    this.carregar();
  }

  protected escolherAba(aba: Aba): void {
    this.aba.set(aba);
    this.carregar();
  }

  protected baixar(formato: 'csv' | 'pdf'): void {
    this.baixando.set(formato);
    this.api.baixarRelatorio(this.aba(), formato, this.periodo.inicio, this.periodo.fim).subscribe({
      next: (arquivo) => {
        this.baixando.set('');
        salvarArquivo(arquivo.nome, arquivo.conteudo);
      },
      error: () => {
        this.baixando.set('');
        this.avisos.erro('Não foi possível gerar o arquivo. Confira o período.');
      },
    });
  }

  /** "R$ 1.980,05" nos totais; "+ R$ 81,00" ou "− R$ 46,80" nos degraus do meio. */
  protected rotuloDegrau(degrau: Degrau): string {
    if (degrau.tipo === 'total') return emReais(degrau.valor);
    return (degrau.valor >= 0 ? '+ ' : '− ') + emReais(Math.abs(degrau.valor));
  }

  private carregar(): void {
    const { inicio, fim } = this.periodo;
    if (this.aba() === 'giro') {
      this.api.giro(inicio, fim).subscribe({
        next: (giro) => this.giro.set(giro),
        error: (erro) => this.avisos.erro(erro),
      });
    } else {
      this.api.balanco(inicio, fim).subscribe({
        next: (balanco) => this.balanco.set(balanco),
        error: (erro) => this.avisos.erro(erro),
      });
    }
  }
}
