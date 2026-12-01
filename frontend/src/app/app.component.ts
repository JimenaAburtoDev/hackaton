import { Component } from '@angular/core';
import { ProductoComponent } from './producto/producto.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [ProductoComponent],
  template: `
    <header class="top"><h1>Sistema de gestion</h1></header>
    <main class="contenedor"><app-producto /></main>
  `
})
export class AppComponent {}
