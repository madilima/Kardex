import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { ApiService } from '../api.service';
import { Sessao } from '../sessao';
import { Avisos } from '../shared/avisos';
import { ContagemAlertas } from '../shared/contagem-alertas';
import { iniciais } from '../shared/formatos';
import { Icone, NomeIcone } from '../shared/icone';
import { Logo } from '../shared/logo';
import { TemaService } from '../shared/tema';

interface ItemMenu {
  rota: string;
  rotulo: string;
  icone: NomeIcone;
}

/** Layout das telas logadas: menu lateral escuro, barra do topo e a área da página. */
@Component({
  selector: 'app-shell',
  imports: [FormsModule, Icone, Logo, RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './shell.html',
  styleUrl: './shell.css',
})
export class Shell {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  protected readonly sessao = inject(Sessao);
  protected readonly tema = inject(TemaService);
  protected readonly avisos = inject(Avisos);
  protected readonly alertas = inject(ContagemAlertas);

  protected readonly operacao: ItemMenu[] = [
    { rota: '/painel', rotulo: 'Painel', icone: 'painel' },
    { rota: '/produtos', rotulo: 'Produtos', icone: 'produtos' },
    { rota: '/movimentacoes', rotulo: 'Movimentações', icone: 'movimentacoes' },
    { rota: '/alertas', rotulo: 'Alertas', icone: 'alertas' },
  ];

  protected readonly gestao: ItemMenu[] = [
    { rota: '/relatorios', rotulo: 'Relatórios', icone: 'relatorios' },
    { rota: '/categorias', rotulo: 'Categorias', icone: 'categorias' },
    { rota: '/usuarios', rotulo: 'Usuários', icone: 'usuarios' },
  ];

  protected busca = '';
  protected verificando = false;

  constructor() {
    this.alertas.atualizar();
    this.router.events
      .pipe(filter((evento) => evento instanceof NavigationEnd))
      .subscribe(() => this.alertas.atualizar());
  }

  protected iniciais(nome: string): string {
    return iniciais(nome);
  }

  /** Busca do topo: abre a lista de produtos já filtrada. */
  protected buscar(): void {
    this.router.navigate(['/produtos'], { queryParams: { busca: this.busca.trim() || null } });
  }

  protected alternarTema(): void {
    this.tema.escolher(this.tema.atual() === 'claro' ? 'escuro' : 'claro');
  }

  /** Roda agora a rotina que normalmente roda às 7h (log + e-mail). */
  protected verificarAgora(): void {
    this.verificando = true;
    this.api.verificarAlertasAgora().subscribe({
      next: (alertas) => {
        this.verificando = false;
        this.avisos.ok(
          alertas.total
            ? `${alertas.total} alerta(s) enviados para o log e o e-mail.`
            : 'Nenhum alerta hoje: nada foi enviado.',
        );
      },
      error: (erro) => {
        this.verificando = false;
        this.avisos.erro(erro);
      },
    });
  }

  protected sair(): void {
    this.sessao.sair();
    this.router.navigate(['/login']);
  }
}
