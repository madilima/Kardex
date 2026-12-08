import { Pipe, PipeTransform } from '@angular/core';
import { SituacaoValidade, TipoMovimentacao, UnidadeMedida } from '../models';
import { quantidade } from './formatos';

/** Nome e cor (classe .pilula / .selo de styles.css) de cada tipo de movimentação. */
export const TIPOS: Record<
  TipoMovimentacao,
  { rotulo: string; cor: string; icone: 'entrada' | 'saida' | 'perda' | 'ajuste' }
> = {
  ENTRADA: { rotulo: 'Entrada', cor: 'verde', icone: 'entrada' },
  SAIDA: { rotulo: 'Saída', cor: 'lilas', icone: 'saida' },
  PERDA: { rotulo: 'Perda', cor: 'pessego', icone: 'perda' },
  AJUSTE_POSITIVO: { rotulo: 'Ajuste +', cor: 'azul', icone: 'ajuste' },
  AJUSTE_NEGATIVO: { rotulo: 'Ajuste −', cor: 'azul', icone: 'ajuste' },
};

export const SITUACOES: Record<SituacaoValidade, { rotulo: string; cor: string }> = {
  VENCIDO: { rotulo: 'Vencido', cor: 'pessego' },
  VENCE_EM_BREVE: { rotulo: 'Vence em breve', cor: 'ambar' },
  DENTRO_DA_VALIDADE: { rotulo: 'Na validade', cor: 'verde' },
  SEM_VALIDADE: { rotulo: 'Sem validade', cor: '' },
};

/** Entradas e ajustes positivos somam no estoque; o resto subtrai. */
export function somaNoEstoque(tipo: TipoMovimentacao): boolean {
  return tipo === 'ENTRADA' || tipo === 'AJUSTE_POSITIVO';
}

/** {{ 2.5 | qtd: 'KG' }} -> "2,5 kg" */
@Pipe({ name: 'qtd' })
export class QtdPipe implements PipeTransform {
  transform(valor: number | null | undefined, unidade: UnidadeMedida): string {
    return valor == null ? '—' : quantidade(valor, unidade);
  }
}

/** "Vence em 3 dias", "Vence hoje", "Venceu há 2 dias" */
@Pipe({ name: 'prazo' })
export class PrazoPipe implements PipeTransform {
  transform(dias: number | null | undefined): string {
    if (dias == null) return 'Sem validade';
    if (dias === 0) return 'Vence hoje';
    if (dias === 1) return 'Vence amanhã';
    if (dias > 1) return `Vence em ${dias} dias`;
    return dias === -1 ? 'Venceu ontem' : `Venceu há ${-dias} dias`;
  }
}
