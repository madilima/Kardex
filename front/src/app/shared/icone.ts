import { Component, input } from '@angular/core';

// Ícones de traço simples (24x24), desenhados como caminhos SVG.
const ICONES = {
  painel: ['M3 3h7v9H3z', 'M14 3h7v5h-7z', 'M14 12h7v9h-7z', 'M3 16h7v5H3z'],
  produtos: ['M21 8 12 3 3 8v8l9 5 9-5z', 'm3 8 9 5 9-5', 'M12 13v8'],
  movimentacoes: ['M7 4 3 8l4 4', 'M3 8h14', 'm17 20 4-4-4-4', 'M21 16H7'],
  alertas: ['M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9', 'M10.3 21a1.94 1.94 0 0 0 3.4 0'],
  relatorios: ['M3 3v18h18', 'M8 17v-5', 'M13 17V8', 'M18 17v-9'],
  categorias: ['M12 2H2v10l9.29 9.29a1 1 0 0 0 1.41 0l8.6-8.6a1 1 0 0 0 0-1.41z', 'M7 7h.01'],
  usuarios: [
    'M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2',
    'M13 7a4 4 0 1 1-8 0a4 4 0 0 1 8 0z',
    'M22 21v-2a4 4 0 0 0-3-3.87',
    'M16 3.13a4 4 0 0 1 0 7.75',
  ],
  sair: ['M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4', 'm16 17 5-5-5-5', 'M21 12H9'],
  entrada: ['M12 3v12', 'm7 10 5 5 5-5', 'M5 21h14'],
  saida: ['M12 15V3', 'm7 8 5-5 5 5', 'M5 21h14'],
  perda: [
    'M3 6h18',
    'M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6',
    'M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2',
    'M10 11v6',
    'M14 11v6',
  ],
  ajuste: [
    'M4 21v-7',
    'M4 10V3',
    'M12 21v-9',
    'M12 8V3',
    'M20 21v-5',
    'M20 12V3',
    'M1 14h6',
    'M9 8h6',
    'M17 16h6',
  ],
  busca: ['M19 11a8 8 0 1 1-16 0a8 8 0 0 1 16 0z', 'm21 21-4.3-4.3'],
  mais: ['M12 5v14', 'M5 12h14'],
  fechar: ['M18 6 6 18', 'm6 6 12 12'],
  check: ['M20 6 9 17l-5-5'],
  editar: ['M12 20h9', 'M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4z'],
  esquerda: ['m15 18-6-6 6-6'],
  direita: ['m9 18 6-6-6-6'],
  seta: ['M7 17 17 7', 'M7 7h10v10'],
  relogio: ['M22 12a10 10 0 1 1-20 0a10 10 0 0 1 20 0z', 'M12 6v6l4 2'],
  calendario: [
    'M3 6a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z',
    'M16 2v4',
    'M8 2v4',
    'M3 10h18',
  ],
  dinheiro: ['M12 2v20', 'M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6'],
  aviso: [
    'M12 9v4',
    'M12 17h.01',
    'M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z',
  ],
  baixar: ['M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4', 'm7 10 5 5 5-5', 'M12 15V3'],
  escudo: ['M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z'],
  camadas: ['m12 2 10 5-10 5L2 7z', 'm2 17 10 5 10-5', 'm2 12 10 5 10-5'],
  sol: [
    'M16 12a4 4 0 1 1-8 0a4 4 0 0 1 8 0z',
    'M12 2v2',
    'M12 20v2',
    'm4.93 4.93 1.41 1.41',
    'm17.66 17.66 1.41 1.41',
    'M2 12h2',
    'M20 12h2',
    'm6.34 17.66-1.41 1.41',
    'm19.07 4.93-1.41 1.41',
  ],
  lua: ['M12 3a6 6 0 0 0 9 9a9 9 0 1 1-9-9z'],
} as const;

export type NomeIcone = keyof typeof ICONES;

/** <app-icone nome="produtos" /> — herda a cor do texto (currentColor). */
@Component({
  selector: 'app-icone',
  host: { style: 'display: inline-flex; flex: none' },
  template: `
    <svg
      viewBox="0 0 24 24"
      [attr.width]="tamanho()"
      [attr.height]="tamanho()"
      fill="none"
      stroke="currentColor"
      stroke-width="1.8"
      stroke-linecap="round"
      stroke-linejoin="round"
      aria-hidden="true"
    >
      @for (caminho of caminhos(); track $index) {
        <path [attr.d]="caminho" />
      }
    </svg>
  `,
})
export class Icone {
  readonly nome = input.required<NomeIcone>();
  readonly tamanho = input(20);

  protected caminhos(): readonly string[] {
    return ICONES[this.nome()];
  }
}
