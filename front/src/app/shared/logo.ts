import { Component, input } from '@angular/core';

/** Marca do Kardex: uma ficha de estoque (três linhas que diminuem, como um saldo baixando). */
@Component({
  selector: 'app-logo',
  host: { style: 'display: inline-flex' },
  template: `
    <svg viewBox="0 0 32 32" [attr.width]="tamanho()" [attr.height]="tamanho()" aria-hidden="true">
      <rect width="32" height="32" rx="10" fill="var(--destaque)" />
      <rect x="8" y="8" width="16" height="4" rx="2" fill="var(--destaque-texto)" />
      <rect x="8" y="14" width="12" height="4" rx="2" fill="var(--destaque-texto)" opacity=".65" />
      <rect x="8" y="20" width="8" height="4" rx="2" fill="var(--destaque-texto)" opacity=".4" />
    </svg>
  `,
})
export class Logo {
  readonly tamanho = input(36);
}
