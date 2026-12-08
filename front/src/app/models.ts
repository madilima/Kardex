// Formatos das respostas da API (espelham os records de controller/response no back).
// Datas chegam como texto ISO: "2026-12-07" ou "2026-12-07T10:00:00".

export type Perfil = 'ADMIN' | 'OPERADOR';
export type UnidadeMedida = 'UN' | 'CX' | 'PCT' | 'KG' | 'L' | 'M';
export type TipoMovimentacao =
  'ENTRADA' | 'SAIDA' | 'PERDA' | 'AJUSTE_POSITIVO' | 'AJUSTE_NEGATIVO';
export type SituacaoValidade = 'SEM_VALIDADE' | 'DENTRO_DA_VALIDADE' | 'VENCE_EM_BREVE' | 'VENCIDO';

export const UNIDADES: { valor: UnidadeMedida; rotulo: string; fracionavel: boolean }[] = [
  { valor: 'UN', rotulo: 'Unidade (un)', fracionavel: false },
  { valor: 'CX', rotulo: 'Caixa (cx)', fracionavel: false },
  { valor: 'PCT', rotulo: 'Pacote (pct)', fracionavel: false },
  { valor: 'KG', rotulo: 'Quilo (kg)', fracionavel: true },
  { valor: 'L', rotulo: 'Litro (L)', fracionavel: true },
  { valor: 'M', rotulo: 'Metro (m)', fracionavel: true },
];

export interface Usuario {
  id: number;
  nome: string;
  login: string;
  perfil: Perfil;
  ativo: boolean;
}

export interface Categoria {
  id: number;
  nome: string;
  descricao: string | null;
}

export interface Produto {
  id: number;
  sku: string;
  nome: string;
  descricao: string | null;
  categoriaId: number;
  categoriaNome: string;
  unidadeMedida: UnidadeMedida;
  precoCusto: number;
  precoVenda: number;
  estoqueMinimo: number;
  estoqueAtual: number;
  perecivel: boolean;
  ativo: boolean;
  abaixoDoMinimo: boolean;
}

export interface Lote {
  id: number;
  codigo: string;
  validade: string | null;
  situacao: SituacaoValidade;
  diasParaVencer: number | null;
  dataEntrada: string;
  quantidadeInicial: number;
  saldo: number;
  custoUnitario: number;
  valorEmEstoque: number;
}

export interface ProdutoDetalhe {
  produto: Produto;
  estoqueDisponivel: number;
  estoqueVencido: number;
  valorEmEstoque: number;
  lotesNaOrdemDeSaida: Lote[];
}

export interface Movimentacao {
  id: number;
  codigoOperacao: string;
  dataHora: string;
  tipo: TipoMovimentacao;
  produtoId: number;
  sku: string;
  produtoNome: string;
  loteId: number;
  lote: string;
  quantidade: number;
  saldoLoteApos: number;
  estoqueProdutoApos: number;
  custoUnitario: number;
  motivo: string | null;
  usuario: string;
}

export interface Operacao {
  codigoOperacao: string;
  tipo: TipoMovimentacao;
  produtoId: number;
  sku: string;
  quantidade: number;
  estoqueAtual: number;
  movimentacoes: Movimentacao[];
}

export interface Pagina<T> {
  conteudo: T[];
  pagina: number;
  tamanho: number;
  totalElementos: number;
  totalPaginas: number;
}

export interface EstoqueBaixo {
  produtoId: number;
  sku: string;
  nome: string;
  unidadeMedida: UnidadeMedida;
  estoqueAtual: number;
  estoqueMinimo: number;
  faltam: number;
}

export interface LoteAlerta {
  loteId: number;
  produtoId: number;
  sku: string;
  produtoNome: string;
  lote: string;
  validade: string;
  diasParaVencer: number;
  saldo: number;
  unidadeMedida: UnidadeMedida;
  valorEmRisco: number;
}

export interface Alertas {
  geradoEm: string;
  diasAntecedencia: number;
  total: number;
  estoqueBaixo: EstoqueBaixo[];
  vencendo: LoteAlerta[];
  vencidos: LoteAlerta[];
}

export interface MovimentoDoDia {
  data: string;
  entradas: number;
  saidas: number;
  perdas: number;
}

export interface Painel {
  geradoEm: string;
  produtosAtivos: number;
  produtosAbaixoDoMinimo: number;
  valorEmEstoque: number;
  lotesVencendo: number;
  lotesVencidos: number;
  dias: MovimentoDoDia[];
}

export interface GiroProduto {
  produtoId: number;
  sku: string;
  nome: string;
  unidadeMedida: UnidadeMedida;
  estoqueInicial: number;
  estoqueFinal: number;
  estoqueMedio: number;
  saidas: number;
  perdas: number;
  custoDasSaidas: number;
  giro: number | null;
  coberturaDias: number | null;
}

export interface Giro {
  inicio: string;
  fim: string;
  dias: number;
  geradoEm: string;
  custoDasSaidas: number;
  estoqueMedioValor: number;
  giroGeral: number | null;
  produtos: GiroProduto[];
}

export interface BalancoLinha {
  produtoId: number | null;
  sku: string | null;
  nome: string;
  estoqueInicial: number;
  entradas: number;
  saidas: number;
  perdas: number;
  ajustes: number;
  estoqueFinal: number;
}

export interface Balanco {
  inicio: string;
  fim: string;
  geradoEm: string;
  total: BalancoLinha;
  produtos: BalancoLinha[];
}

// ---------- Corpos das requisições ----------

export interface ProdutoForm {
  sku: string;
  nome: string;
  descricao: string;
  categoriaId: number | null;
  unidadeMedida: UnidadeMedida;
  precoCusto: number | null;
  precoVenda: number | null;
  estoqueMinimo: number | null;
  perecivel: boolean;
}
