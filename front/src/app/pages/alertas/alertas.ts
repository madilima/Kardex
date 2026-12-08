import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../api.service';
import { Alertas as DadosDosAlertas } from '../../models';
import { Sessao } from '../../sessao';
import { Anel } from '../../shared/anel';
import { Avisos } from '../../shared/avisos';
import { ContagemAlertas } from '../../shared/contagem-alertas';
import { Icone } from '../../shared/icone';
import { PrazoPipe, QtdPipe } from '../../shared/rotulos';

/** Página /alertas: o que a rotina diária enviaria agora. O admin pode rodá-la na hora. */
@Component({
  selector: 'app-alertas',
  imports: [Anel, CurrencyPipe, DatePipe, Icone, PrazoPipe, QtdPipe, RouterLink],
  templateUrl: './alertas.html',
  styles: `
    .colunas {
      display: grid;
      gap: 18px;
      grid-template-columns: repeat(3, minmax(0, 1fr));
      align-items: start;
    }
    @media (max-width: 1100px) {
      .colunas {
        grid-template-columns: 1fr;
      }
    }
    .card-cabecalho h2 {
      display: flex;
      align-items: center;
      gap: 10px;
    }
    .contagem {
      display: grid;
      place-items: center;
      min-width: 26px;
      height: 26px;
      padding: 0 8px;
      border-radius: 999px;
      background: var(--superficie-2);
      font-size: 12.5px;
    }
    a.linha {
      text-decoration: none;
      color: inherit;
      flex-wrap: wrap;
    }
    a.linha:hover {
      background: var(--borda);
    }
    .linha-texto strong {
      white-space: normal;
    }
    .risco {
      width: 100%;
      display: flex;
      justify-content: space-between;
      font-size: 12px;
      color: var(--texto-3);
    }
  `,
})
export class Alertas {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(Avisos);
  private readonly contagem = inject(ContagemAlertas);
  protected readonly sessao = inject(Sessao);

  protected readonly alertas = signal<DadosDosAlertas | null>(null);
  protected readonly verificando = signal(false);

  constructor() {
    this.carregar();
  }

  protected percentual(atual: number, minimo: number): number {
    return minimo > 0 ? (atual / minimo) * 100 : 100;
  }

  protected verificarAgora(): void {
    this.verificando.set(true);
    this.api.verificarAlertasAgora().subscribe({
      next: (alertas) => {
        this.verificando.set(false);
        this.alertas.set(alertas);
        this.avisos.ok(
          alertas.total
            ? `${alertas.total} alerta(s) enviados para o log e o e-mail.`
            : 'Nenhum alerta: nada foi enviado.',
        );
      },
      error: (erro) => {
        this.verificando.set(false);
        this.avisos.erro(erro);
      },
    });
  }

  private carregar(): void {
    this.api.alertas().subscribe({
      next: (alertas) => {
        this.alertas.set(alertas);
        this.contagem.total.set(alertas.total);
      },
      error: (erro) => this.avisos.erro(erro),
    });
  }
}
