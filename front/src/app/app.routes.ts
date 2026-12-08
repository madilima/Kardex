import { Routes } from '@angular/router';
import { Shell } from './layout/shell';
import { Alertas } from './pages/alertas/alertas';
import { Categorias } from './pages/categorias/categorias';
import { Login } from './pages/login/login';
import { Movimentacoes } from './pages/movimentacoes/movimentacoes';
import { Painel } from './pages/painel/painel';
import { ProdutoDetalhe } from './pages/produto/produto';
import { Produtos } from './pages/produtos/produtos';
import { Relatorios } from './pages/relatorios/relatorios';
import { Usuarios } from './pages/usuarios/usuarios';
import { logado, soAdmin } from './sessao';

// As páginas vão no bundle principal (são poucas e pequenas): a navegação pelo menu
// nunca espera baixar um arquivo novo no momento do clique.
export const routes: Routes = [
  { path: 'login', title: 'Entrar | Kardex', component: Login },
  {
    path: '',
    component: Shell,
    canActivate: [logado],
    children: [
      { path: '', redirectTo: 'painel', pathMatch: 'full' },
      { path: 'painel', title: 'Painel | Kardex', component: Painel },
      { path: 'produtos', title: 'Produtos | Kardex', component: Produtos },
      { path: 'produtos/:id', title: 'Produto | Kardex', component: ProdutoDetalhe },
      { path: 'movimentacoes', title: 'Movimentações | Kardex', component: Movimentacoes },
      { path: 'alertas', title: 'Alertas | Kardex', component: Alertas },
      {
        path: 'relatorios',
        title: 'Relatórios | Kardex',
        component: Relatorios,
        canActivate: [soAdmin],
      },
      {
        path: 'categorias',
        title: 'Categorias | Kardex',
        component: Categorias,
        canActivate: [soAdmin],
      },
      { path: 'usuarios', title: 'Usuários | Kardex', component: Usuarios, canActivate: [soAdmin] },
    ],
  },
  { path: '**', redirectTo: 'painel' },
];
