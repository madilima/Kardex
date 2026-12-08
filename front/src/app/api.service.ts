import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map } from 'rxjs';
import {
  Alertas,
  Balanco,
  Categoria,
  Giro,
  Movimentacao,
  Operacao,
  Pagina,
  Painel,
  Perfil,
  Produto,
  ProdutoDetalhe,
  ProdutoForm,
  Lote,
  TipoMovimentacao,
  Usuario,
} from './models';

export const API_URL = 'http://localhost:8080';

type Filtros = Record<string, string | number | boolean | null | undefined>;

/** Monta a query string só com os filtros preenchidos (ignora vazios e false). */
function parametros(filtros: Filtros): HttpParams {
  let params = new HttpParams();
  for (const [campo, valor] of Object.entries(filtros)) {
    if (valor === false) continue;
    const texto = String(valor ?? '').trim();
    if (texto) {
      params = params.set(campo, texto);
    }
  }
  return params;
}

/** Um arquivo baixado (relatório CSV ou PDF) e o nome que a API sugeriu. */
export interface Arquivo {
  nome: string;
  conteudo: Blob;
}

/**
 * Todas as chamadas HTTP ao back-end ficam aqui; as páginas não usam o HttpClient direto.
 * O login (cabeçalho Authorization) é colocado pelo interceptor em sessao.ts.
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  // ---------- Login e usuários ----------

  /** Também serve para conferir usuário e senha: 401 se estiverem errados. */
  eu(autorizacao?: string) {
    const headers = autorizacao ? { Authorization: autorizacao } : undefined;
    return this.http.get<Usuario>(`${API_URL}/usuarios/eu`, { headers });
  }

  listarUsuarios() {
    return this.http.get<Usuario[]>(`${API_URL}/usuarios`);
  }

  criarUsuario(usuario: { nome: string; login: string; senha: string; perfil: Perfil }) {
    return this.http.post<Usuario>(`${API_URL}/usuarios`, usuario);
  }

  alterarSituacaoUsuario(id: number, ativo: boolean) {
    return this.http.patch<Usuario>(
      `${API_URL}/usuarios/${id}/${ativo ? 'reativar' : 'inativar'}`,
      {},
    );
  }

  // ---------- Painel e alertas ----------

  painel() {
    return this.http.get<Painel>(`${API_URL}/painel`);
  }

  alertas() {
    return this.http.get<Alertas>(`${API_URL}/alertas`);
  }

  verificarAlertasAgora() {
    return this.http.post<Alertas>(`${API_URL}/alertas/verificar`, {});
  }

  // ---------- Categorias ----------

  listarCategorias() {
    return this.http.get<Categoria[]>(`${API_URL}/categorias`);
  }

  salvarCategoria(categoria: { nome: string; descricao: string }, id?: number) {
    return id
      ? this.http.put<Categoria>(`${API_URL}/categorias/${id}`, categoria)
      : this.http.post<Categoria>(`${API_URL}/categorias`, categoria);
  }

  excluirCategoria(id: number) {
    return this.http.delete<void>(`${API_URL}/categorias/${id}`);
  }

  // ---------- Produtos ----------

  listarProdutos(
    filtros: {
      categoriaId?: number | null;
      busca?: string;
      abaixoDoMinimo?: boolean;
      incluirInativos?: boolean;
    } = {},
  ) {
    return this.http.get<Produto[]>(`${API_URL}/produtos`, { params: parametros(filtros) });
  }

  produto(id: number) {
    return this.http.get<ProdutoDetalhe>(`${API_URL}/produtos/${id}`);
  }

  lotes(produtoId: number) {
    return this.http.get<Lote[]>(`${API_URL}/produtos/${produtoId}/lotes`);
  }

  cadastrarProduto(produto: ProdutoForm) {
    return this.http.post<Produto>(`${API_URL}/produtos`, produto);
  }

  alterarProduto(id: number, produto: Omit<ProdutoForm, 'sku' | 'unidadeMedida' | 'perecivel'>) {
    return this.http.put<Produto>(`${API_URL}/produtos/${id}`, produto);
  }

  alterarSituacaoProduto(id: number, ativo: boolean) {
    return this.http.patch<Produto>(
      `${API_URL}/produtos/${id}/${ativo ? 'reativar' : 'inativar'}`,
      {},
    );
  }

  // ---------- Movimentações ----------

  registrarEntrada(entrada: {
    produtoId: number;
    codigoLote: string;
    validade: string | null;
    quantidade: number;
    custoUnitario: number | null;
    observacao: string;
  }) {
    return this.http.post<Operacao>(`${API_URL}/movimentacoes/entradas`, entrada);
  }

  registrarSaida(saida: { produtoId: number; quantidade: number; observacao: string }) {
    return this.http.post<Operacao>(`${API_URL}/movimentacoes/saidas`, saida);
  }

  registrarPerda(perda: { loteId: number; quantidade: number; motivo: string }) {
    return this.http.post<Operacao>(`${API_URL}/movimentacoes/perdas`, perda);
  }

  ajustar(ajuste: { loteId: number; contagem: number; motivo: string }) {
    return this.http.post<Operacao>(`${API_URL}/movimentacoes/ajustes`, ajuste);
  }

  movimentacoes(filtros: {
    inicio?: string;
    fim?: string;
    produtoId?: number | null;
    tipo?: TipoMovimentacao | null;
    usuario?: string;
    pagina?: number;
    tamanho?: number;
  }) {
    return this.http.get<Pagina<Movimentacao>>(`${API_URL}/movimentacoes`, {
      params: parametros(filtros),
    });
  }

  // ---------- Relatórios ----------

  giro(inicio: string, fim: string) {
    return this.http.get<Giro>(`${API_URL}/relatorios/giro`, {
      params: parametros({ inicio, fim }),
    });
  }

  balanco(inicio: string, fim: string) {
    return this.http.get<Balanco>(`${API_URL}/relatorios/balanco`, {
      params: parametros({ inicio, fim }),
    });
  }

  /** relatorio: "giro" ou "balanco"; formato: "csv" ou "pdf". */
  baixarRelatorio(
    relatorio: 'giro' | 'balanco',
    formato: 'csv' | 'pdf',
    inicio: string,
    fim: string,
  ) {
    return this.http
      .get(`${API_URL}/relatorios/${relatorio}/${formato}`, {
        params: parametros({ inicio, fim }),
        responseType: 'blob',
        observe: 'response',
      })
      .pipe(
        map((resposta): Arquivo => {
          // Content-Disposition: attachment; filename="giro-de-estoque_2026-11-08_a_2026-12-07.csv"
          const disposicao = resposta.headers.get('Content-Disposition') ?? '';
          const nome = /filename="?([^";]+)"?/.exec(disposicao)?.[1] ?? `${relatorio}.${formato}`;
          return { nome, conteudo: resposta.body! };
        }),
      );
  }
}
