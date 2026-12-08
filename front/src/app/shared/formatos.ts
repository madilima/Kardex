import { UnidadeMedida } from '../models';

// Formatação para usar no TypeScript (ex.: mensagens). Nos templates, prefira os
// pipes "currency", "number" e "date", ou o pipe "qtd" (rotulos.ts).

const SIGLAS: Record<UnidadeMedida, string> = {
  UN: 'un',
  CX: 'cx',
  PCT: 'pct',
  KG: 'kg',
  L: 'L',
  M: 'm',
};

/** 12 -> "12 un"; 2.5 + KG -> "2,5 kg" */
export function quantidade(valor: number, unidade: UnidadeMedida): string {
  return `${valor.toLocaleString('pt-BR', { maximumFractionDigits: 3 })} ${SIGLAS[unidade]}`;
}

export function sigla(unidade: UnidadeMedida): string {
  return SIGLAS[unidade];
}

/** 2.5 -> "R$ 2,50" */
export function emReais(valor: number): string {
  return valor.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

/** Valor compacto para eixos de gráfico: 1500 -> "1,5 mil". */
export function emReaisCompacto(valor: number): string {
  if (Math.abs(valor) >= 1000) {
    return `${(valor / 1000).toLocaleString('pt-BR', { maximumFractionDigits: 1 })} mil`;
  }
  return valor.toLocaleString('pt-BR', { maximumFractionDigits: 0 });
}

/** Data local no formato da API: "2026-12-07" (sem passar por UTC). */
export function dataIso(data: Date): string {
  const ano = data.getFullYear();
  const mes = String(data.getMonth() + 1).padStart(2, '0');
  const dia = String(data.getDate()).padStart(2, '0');
  return `${ano}-${mes}-${dia}`;
}

/** Hoje menos N dias, no formato da API. */
export function diasAtras(dias: number): string {
  const data = new Date();
  data.setDate(data.getDate() - dias);
  return dataIso(data);
}

/** "2026-12-07" -> Date local (new Date("2026-12-07") seria meia-noite em UTC, e no Brasil viraria o dia 6). */
export function deIso(data: string): Date {
  const [ano, mes, dia] = data.slice(0, 10).split('-').map(Number);
  return new Date(ano, mes - 1, dia);
}

/** Iniciais para o avatar: "Marta Ribeiro" -> "MR". */
export function iniciais(nome: string): string {
  const partes = nome.trim().split(/\s+/);
  return (
    (partes[0]?.[0] ?? '') + (partes.length > 1 ? partes[partes.length - 1][0] : '')
  ).toUpperCase();
}

/** Salva um arquivo baixado da API (relatório) com o nome sugerido. */
export function salvarArquivo(nome: string, conteudo: Blob): void {
  const url = URL.createObjectURL(conteudo);
  const link = document.createElement('a');
  link.href = url;
  link.download = nome;
  link.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
