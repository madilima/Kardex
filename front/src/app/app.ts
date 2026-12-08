import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

/** A tela de login ocupa a página toda; o resto fica dentro do layout com menu (layout/shell.ts). */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet],
  template: `<router-outlet />`,
})
export class App {}
