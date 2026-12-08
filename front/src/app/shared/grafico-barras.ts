import { Component, computed, input, signal } from '@angular/core';
import { emReais, emReaisCompacto } from './formatos';

export interface Barra {
  rotulo: string; // embaixo da barra (ex.: "07")
  dica: string; // no balão (ex.: "seg, 07/12")
  valor: number;
}

/**
 * Gráfico de colunas em HTML/CSS (sem biblioteca), no estilo das referências:
 * colunas finas escuras, a maior em destaque, e um balão com o valor ao passar o mouse
 * (ou ao focar com o teclado). Os valores são em R$.
 */
@Component({
  selector: 'app-grafico-barras',
  styles: `
    :host {
      display: block;
    }
    .area {
      position: relative;
      display: grid;
      grid-template-columns: auto 1fr;
      gap: 10px;
    }
    .eixo {
      display: flex;
      flex-direction: column;
      justify-content: space-between;
      height: var(--altura);
      font-size: 11px;
      color: var(--texto-3);
      text-align: right;
      font-variant-numeric: tabular-nums;
      transform: translateY(-6px);
    }
    .colunas {
      position: relative;
      height: var(--altura);
      display: flex;
      align-items: flex-end;
      gap: 4px;
      border-bottom: 1px solid var(--borda);
    }
    .guia {
      position: absolute;
      left: 0;
      right: 0;
      border-top: 1px dashed var(--borda);
      pointer-events: none;
    }
    .coluna {
      position: relative;
      flex: 1;
      height: 100%;
      display: flex;
      align-items: flex-end;
      justify-content: center;
      padding: 0;
      border: 0;
      border-radius: 6px;
      background: transparent;
      cursor: default;
    }
    .coluna:hover,
    .coluna:focus-visible {
      background: var(--superficie-2);
      opacity: 1;
    }
    .coluna span {
      width: min(10px, 70%);
      min-height: 2px;
      border-radius: 999px;
      background: var(--barra);
      transition: height 0.4s ease-out;
    }
    .coluna.maior span,
    .coluna.ativa span {
      background: var(--destaque-forte);
    }
    [data-tema='escuro'] .coluna.maior span,
    [data-tema='escuro'] .coluna.ativa span {
      background: var(--destaque);
    }
    .rotulos {
      display: flex;
      gap: 4px;
      margin: 8px 0 0;
      padding: 0;
      list-style: none;
      font-size: 11px;
      color: var(--texto-3);
    }
    .rotulos li {
      flex: 1;
      text-align: center;
    }
    .balao {
      position: absolute;
      bottom: calc(100% + 8px);
      z-index: 2;
      transform: translateX(-50%);
      padding: 6px 10px;
      border-radius: 10px;
      background: var(--escuro);
      color: var(--escuro-texto);
      font-size: 12px;
      white-space: nowrap;
      pointer-events: none;
      box-shadow: 0 8px 20px rgb(0 0 0 / 20%);
    }
    .balao strong {
      display: block;
      font-size: 13px;
    }
  `,
  template: `
    <div class="area" [style.--altura.px]="altura()">
      <div class="eixo" aria-hidden="true">
        @for (marca of marcas(); track $index) {
          <span>{{ compacto(marca) }}</span>
        }
      </div>
      <div>
        <div class="colunas" role="list" [attr.aria-label]="descricao()">
          @for (marca of marcas(); track $index) {
            <div class="guia" [style.bottom.%]="(marca / teto()) * 100"></div>
          }
          @for (barra of barras(); track $index) {
            <button
              type="button"
              class="coluna"
              role="listitem"
              [class.maior]="$index === indiceMaior() && ativa() === null"
              [class.ativa]="$index === ativa()"
              [attr.aria-label]="barra.dica + ': ' + reais(barra.valor)"
              (mouseenter)="ativa.set($index)"
              (mouseleave)="ativa.set(null)"
              (focus)="ativa.set($index)"
              (blur)="ativa.set(null)"
            >
              <span [style.height.%]="(barra.valor / teto()) * 100"></span>
              @if ($index === ativa()) {
                <div class="balao" style="left: 50%">
                  <strong>{{ reais(barra.valor) }}</strong>{{ barra.dica }}
                </div>
              }
            </button>
          }
        </div>
        <ul class="rotulos" aria-hidden="true">
          @for (barra of barras(); track $index) {
            <li>{{ $index % passoRotulo() === 0 ? barra.rotulo : '' }}</li>
          }
        </ul>
      </div>
    </div>
  `,
})
export class GraficoBarras {
  readonly barras = input.required<Barra[]>();
  readonly altura = input(200);
  readonly descricao = input('Gráfico de colunas');

  protected readonly ativa = signal<number | null>(null);

  /** Um teto "redondo" acima do maior valor, para as marcas do eixo ficarem bonitas. */
  protected readonly teto = computed(() => {
    const maior = Math.max(...this.barras().map((barra) => barra.valor), 0);
    if (maior === 0) return 100;
    const ordem = 10 ** Math.floor(Math.log10(maior));
    return Math.ceil(maior / ordem) * ordem;
  });

  protected readonly marcas = computed(() =>
    [4, 3, 2, 1, 0].map((parte) => (this.teto() * parte) / 4),
  );

  protected readonly indiceMaior = computed(() => {
    const valores = this.barras().map((barra) => barra.valor);
    const maior = Math.max(...valores);
    return maior > 0 ? valores.indexOf(maior) : -1;
  });

  /** Com muitas colunas, mostra só um rótulo a cada N. */
  protected readonly passoRotulo = computed(() => Math.ceil(this.barras().length / 10));

  protected compacto(valor: number): string {
    return emReaisCompacto(valor);
  }

  protected reais(valor: number): string {
    return emReais(valor);
  }
}
