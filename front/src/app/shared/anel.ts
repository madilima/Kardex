import { Component, computed, input } from '@angular/core';

/**
 * Anel de progresso (0 a 100%), com o número no meio.
 * Usado para "quanto do estoque mínimo ainda existe".
 */
@Component({
  selector: 'app-anel',
  host: { style: 'display: inline-grid; place-items: center; position: relative; flex: none' },
  styles: `
    svg {
      transform: rotate(-90deg);
    }
    .trilho {
      stroke: var(--barra-suave);
    }
    .valor {
      stroke: var(--barra);
      transition: stroke-dashoffset 0.4s ease-out;
    }
    .valor.alerta {
      stroke: var(--pessego);
    }
    span {
      position: absolute;
      font-size: 11px;
      font-weight: 700;
      font-variant-numeric: tabular-nums;
    }
  `,
  template: `
    <svg [attr.width]="tamanho()" [attr.height]="tamanho()" viewBox="0 0 44 44" aria-hidden="true">
      <circle class="trilho" cx="22" cy="22" r="18" fill="none" stroke-width="5" />
      <circle
        class="valor"
        [class.alerta]="alerta()"
        cx="22"
        cy="22"
        r="18"
        fill="none"
        stroke-width="5"
        stroke-linecap="round"
        [attr.stroke-dasharray]="circunferencia"
        [attr.stroke-dashoffset]="deslocamento()"
      />
    </svg>
    <span>{{ limitado() }}%</span>
  `,
})
export class Anel {
  readonly percentual = input.required<number>();
  readonly tamanho = input(46);
  readonly alerta = input(false);

  protected readonly circunferencia = 2 * Math.PI * 18;
  protected readonly limitado = computed(() =>
    Math.round(Math.max(0, Math.min(100, this.percentual()))),
  );
  protected readonly deslocamento = computed(
    () => this.circunferencia * (1 - this.limitado() / 100),
  );
}
