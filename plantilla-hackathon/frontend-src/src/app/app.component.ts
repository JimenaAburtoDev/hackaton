import { Component } from '@angular/core';
import { EstudiantesComponent } from './estudiantes/estudiantes.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [EstudiantesComponent],
  template: '<app-estudiantes></app-estudiantes>'
})
export class AppComponent {}
