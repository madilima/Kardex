import { inject, Injectable, signal } from '@angular/core';
import { ApiService } from '../api.service';

/**
 * Número de alertas mostrado no menu. As páginas chamam atualizar() depois de
 * uma movimentação, para o número acompanhar o estoque.
 */
@Injectable({ providedIn: 'root' })
export class ContagemAlertas {
  private readonly api = inject(ApiService);
  readonly total = signal(0);

  atualizar(): void {
    this.api.alertas().subscribe({
      next: (alertas) => this.total.set(alertas.total),
      error: () => this.total.set(0),
    });
  }
}
