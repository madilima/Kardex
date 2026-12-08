import { Component, ElementRef, afterNextRender, inject, input, output } from '@angular/core';
import { Icone } from './icone';

/**
 * Janela por cima da página: <app-modal titulo="Nova entrada" (fechar)="...">conteúdo</app-modal>
 * Fecha no X, com Esc ou clicando fora. O primeiro campo já vem com o foco.
 */
@Component({
  selector: 'app-modal',
  imports: [Icone],
  host: { '(document:keydown.escape)': 'fechar.emit()' },
  styles: `
    .fundo {
      position: fixed;
      inset: 0;
      z-index: 50;
      display: grid;
      place-items: center;
      padding: 16px;
      background: rgb(10 11 14 / 45%);
      backdrop-filter: blur(3px);
      animation: aparecer 0.15s ease-out;
    }
    .janela {
      width: min(100%, var(--largura, 520px));
      max-height: calc(100vh - 32px);
      overflow: auto;
      padding: 24px;
      border-radius: var(--raio);
      background: var(--superficie);
      box-shadow: 0 24px 60px rgb(0 0 0 / 25%);
      animation: subir 0.18s ease-out;
    }
    .topo {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: 12px;
      margin-bottom: 18px;
    }
    .topo p {
      margin-top: 2px;
      color: var(--texto-3);
      font-size: 13px;
    }
    @keyframes aparecer {
      from {
        opacity: 0;
      }
    }
    @keyframes subir {
      from {
        opacity: 0;
        transform: translateY(8px);
      }
    }
  `,
  template: `
    <div class="fundo" (click)="fechar.emit()">
      <div
        class="janela"
        role="dialog"
        aria-modal="true"
        [attr.aria-label]="titulo()"
        [style.--largura.px]="largura()"
        (click)="$event.stopPropagation()"
      >
        <div class="topo">
          <div>
            <h2>{{ titulo() }}</h2>
            @if (subtitulo()) {
              <p>{{ subtitulo() }}</p>
            }
          </div>
          <button
            type="button"
            class="fantasma icone-so pequeno"
            aria-label="Fechar"
            (click)="fechar.emit()"
          >
            <app-icone nome="fechar" [tamanho]="18" />
          </button>
        </div>
        <ng-content />
      </div>
    </div>
  `,
})
export class Modal {
  readonly titulo = input.required<string>();
  readonly subtitulo = input('');
  readonly largura = input(520);
  readonly fechar = output<void>();

  constructor() {
    const elemento: ElementRef<HTMLElement> = inject(ElementRef);
    afterNextRender(() => {
      elemento.nativeElement.querySelector<HTMLElement>('input, select, textarea')?.focus();
    });
  }
}
