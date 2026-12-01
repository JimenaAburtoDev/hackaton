import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Estudiante } from './estudiante.model';
import { EstudianteService } from './estudiante.service';

// Validador: la fecha no puede ser futura
const fechaPasada = (c: AbstractControl): ValidationErrors | null =>
  c.value && new Date(c.value) >= new Date() ? { futuro: true } : null;

@Component({
  selector: 'app-estudiantes',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
  <div class="contenedor">
    <!-- ADAPTAR: titulo -->
    <h1>Gestión de Estudiantes</h1>

    @if (mensaje) { <div class="alerta ok">{{ mensaje }}</div> }
    @if (error) { <div class="alerta error">{{ error }}</div> }

    <!-- ============ FORMULARIO (registrar / editar) ============ -->
    <form [formGroup]="form" (ngSubmit)="guardar()" class="formulario">
      <h2>{{ editandoId !== null ? 'Editar estudiante' : 'Registrar estudiante' }}</h2>

      <!-- ADAPTAR: un bloque <div class="campo"> por cada campo de la entidad -->
      <div class="campo">
        <label>DNI *</label>
        <input formControlName="dni" maxlength="8" />
        @if (invalido('dni')) { <small class="err">Obligatorio, 8 dígitos numéricos.</small> }
      </div>

      <div class="campo">
        <label>Nombres *</label>
        <input formControlName="nombres" maxlength="100" />
        @if (invalido('nombres')) { <small class="err">Los nombres son obligatorios.</small> }
      </div>

      <div class="campo">
        <label>Apellidos *</label>
        <input formControlName="apellidos" maxlength="100" />
        @if (invalido('apellidos')) { <small class="err">Los apellidos son obligatorios.</small> }
      </div>

      <div class="campo">
        <label>Fecha de nacimiento *</label>
        <input type="date" formControlName="fechaNacimiento" />
        @if (invalido('fechaNacimiento')) { <small class="err">Obligatoria y debe ser una fecha pasada.</small> }
      </div>

      <div class="campo">
        <label>Correo</label>
        <input type="email" formControlName="correo" maxlength="120" />
        @if (invalido('correo')) { <small class="err">Correo con formato inválido.</small> }
      </div>

      <div class="campo">
        <label>Teléfono</label>
        <input formControlName="telefono" maxlength="9" />
        @if (invalido('telefono')) { <small class="err">Debe tener 9 dígitos numéricos.</small> }
      </div>

      <div class="acciones">
        <button type="submit">{{ editandoId !== null ? 'Actualizar' : 'Registrar' }}</button>
        @if (editandoId !== null) { <button type="button" class="secundario" (click)="cancelar()">Cancelar</button> }
      </div>
    </form>

    <!-- ============ BARRA DE HERRAMIENTAS ============ -->
    <div class="barra">
      <button type="button" [class.secundario]="verEliminados" (click)="cambiarVista(false)">Activos</button>
      <button type="button" [class.secundario]="!verEliminados" (click)="cambiarVista(true)">Eliminados</button>

      <span class="espacio"></span>

      <label class="archivo">
        Importar CSV / Excel
        <input type="file" accept=".csv,.xlsx" (change)="importar($event)" hidden />
      </label>
      <button type="button" (click)="exportarPdf()">Exportar PDF</button>
      <button type="button" (click)="exportarExcel()">Exportar Excel</button>
    </div>

    <!-- ============ LISTADO ============ -->
    <div class="tabla-scroll">
      <table>
        <thead>
          <tr>
            <th>ID</th><th>DNI</th><th>Nombres</th><th>Apellidos</th><th>F. nac.</th>
            <th>Correo</th><th>Teléfono</th>
            <th>Registro</th><th>Actualización</th><th>Eliminación</th><th>Restauración</th>
            <th>Acciones</th>
          </tr>
        </thead>
        <tbody>
          @for (e of estudiantes; track e.idEstudiante) {
            <tr>
              <td>{{ e.idEstudiante }}</td>
              <td>{{ e.dni }}</td>
              <td>{{ e.nombres }}</td>
              <td>{{ e.apellidos }}</td>
              <td>{{ e.fechaNacimiento | date: 'dd/MM/yyyy' }}</td>
              <td>{{ e.correo }}</td>
              <td>{{ e.telefono }}</td>
              <td>{{ e.fechaRegistro | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td>{{ e.fechaActualizacion | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td>{{ e.fechaEliminacion | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td>{{ e.fechaRestauracion | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td class="celda-acciones">
                @if (e.estado) {
                  <button type="button" (click)="editar(e)">Editar</button>
                  <button type="button" class="peligro" (click)="eliminar(e)">Eliminar</button>
                } @else {
                  <button type="button" (click)="restaurar(e)">Restaurar</button>
                }
              </td>
            </tr>
          } @empty {
            <tr><td colspan="12">No hay registros.</td></tr>
          }
        </tbody>
      </table>
    </div>
  </div>
  `,
  styles: [`
    .contenedor { max-width: 1200px; margin: 0 auto; padding: 16px; font-family: Arial, sans-serif; }
    .formulario { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 12px;
      border: 1px solid #ccc; border-radius: 8px; padding: 16px; margin-bottom: 16px; }
    .formulario h2 { grid-column: 1 / -1; margin: 0; }
    .campo { display: flex; flex-direction: column; gap: 4px; }
    .campo input { padding: 6px; }
    .acciones { grid-column: 1 / -1; display: flex; gap: 8px; }
    .err { color: #c0392b; }
    .alerta { padding: 10px; border-radius: 6px; margin-bottom: 12px; }
    .alerta.ok { background: #e8f8ee; color: #1e7b3a; }
    .alerta.error { background: #fdecea; color: #b03a2e; }
    .barra { display: flex; gap: 8px; align-items: center; margin-bottom: 12px; flex-wrap: wrap; }
    .espacio { flex: 1; }
    .archivo { background: #2c7be5; color: #fff; padding: 8px 12px; border-radius: 4px; cursor: pointer; }
    button { background: #2c7be5; color: #fff; border: 0; padding: 8px 12px; border-radius: 4px; cursor: pointer; }
    button.secundario { background: #7f8c8d; }
    button.peligro { background: #c0392b; }
    .tabla-scroll { overflow-x: auto; }
    table { width: 100%; border-collapse: collapse; font-size: 13px; }
    th, td { border: 1px solid #ddd; padding: 6px; text-align: left; }
    th { background: #f2f2f2; }
    .celda-acciones { white-space: nowrap; }
    .celda-acciones button { margin-right: 4px; }
  `]
})
export class EstudiantesComponent implements OnInit {
  private fb = inject(FormBuilder);
  private service = inject(EstudianteService);

  estudiantes: Estudiante[] = [];
  verEliminados = false;
  editandoId: number | null = null;
  mensaje = '';
  error = '';

  // ADAPTAR: un control por campo, con sus validaciones (obligatorio y tipo de dato)
  form = this.fb.nonNullable.group({
    dni: ['', [Validators.required, Validators.pattern(/^\d{8}$/)]],
    nombres: ['', [Validators.required, Validators.maxLength(100)]],
    apellidos: ['', [Validators.required, Validators.maxLength(100)]],
    fechaNacimiento: ['', [Validators.required, fechaPasada]],
    correo: ['', [Validators.email, Validators.maxLength(120)]],
    telefono: ['', [Validators.pattern(/^\d{9}$/)]]
  });

  ngOnInit(): void {
    this.cargar();
  }

  invalido(campo: string): boolean {
    const c = this.form.get(campo);
    return !!c && c.invalid && (c.touched || c.dirty);
  }

  private limpiarMensajes(): void {
    this.mensaje = '';
    this.error = '';
  }

  private mostrarError(err: any): void {
    this.mensaje = '';
    const cuerpo = err?.error;
    if (cuerpo?.errores?.length) {
      this.error = cuerpo.errores.join(' | ');
    } else {
      this.error = cuerpo?.mensaje ?? 'No se pudo comunicar con el servidor.';
    }
  }

  cargar(): void {
    this.service.listar(!this.verEliminados).subscribe({
      next: (datos) => (this.estudiantes = datos),
      error: (err) => this.mostrarError(err)
    });
  }

  cambiarVista(eliminados: boolean): void {
    this.verEliminados = eliminados;
    this.limpiarMensajes();
    this.cargar();
  }

  guardar(): void {
    this.limpiarMensajes();
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    // ADAPTAR: armar el objeto con los mismos campos del formulario
    const datos: Estudiante = {
      dni: v.dni.trim(),
      nombres: v.nombres.trim(),
      apellidos: v.apellidos.trim(),
      fechaNacimiento: v.fechaNacimiento,
      correo: v.correo.trim() || null,
      telefono: v.telefono.trim() || null
    };

    const peticion =
      this.editandoId === null
        ? this.service.registrar(datos)
        : this.service.actualizar(this.editandoId, datos);
    const accion = this.editandoId === null ? 'registrado' : 'actualizado';

    peticion.subscribe({
      next: () => {
        this.cancelar();
        this.mensaje = `Registro ${accion} correctamente.`;
        this.cargar();
      },
      error: (err) => this.mostrarError(err)
    });
  }

  editar(e: Estudiante): void {
    this.limpiarMensajes();
    this.editandoId = e.idEstudiante ?? null;
    // ADAPTAR: cargar cada campo en el formulario
    this.form.patchValue({
      dni: e.dni,
      nombres: e.nombres,
      apellidos: e.apellidos,
      fechaNacimiento: e.fechaNacimiento,
      correo: e.correo ?? '',
      telefono: e.telefono ?? ''
    });
    window.scrollTo(0, 0);
  }

  cancelar(): void {
    this.editandoId = null;
    this.form.reset();
  }

  eliminar(e: Estudiante): void {
    if (e.idEstudiante === undefined) { return; }
    if (!confirm('¿Desea eliminar este registro? (eliminación lógica)')) { return; }
    this.limpiarMensajes();
    this.service.eliminar(e.idEstudiante).subscribe({
      next: (r) => { this.mensaje = r.mensaje; this.cargar(); },
      error: (err) => this.mostrarError(err)
    });
  }

  restaurar(e: Estudiante): void {
    if (e.idEstudiante === undefined) { return; }
    this.limpiarMensajes();
    this.service.restaurar(e.idEstudiante).subscribe({
      next: (r) => { this.mensaje = r.mensaje; this.cargar(); },
      error: (err) => this.mostrarError(err)
    });
  }

  importar(event: Event): void {
    this.limpiarMensajes();
    const input = event.target as HTMLInputElement;
    const archivo = input.files?.[0];
    if (!archivo) { return; }
    this.service.importar(archivo).subscribe({
      next: (r) => {
        this.mensaje = `Importación: ${r.insertados} insertados, ${r.omitidos} con error.`;
        if (r.errores.length > 0) {
          this.error = r.errores.join(' | ');
        }
        input.value = '';
        this.cargar();
      },
      error: (err) => { this.mostrarError(err); input.value = ''; }
    });
  }

  // ADAPTAR: nombres de los archivos descargados
  exportarPdf(): void {
    this.service.exportarPdf().subscribe({
      next: (blob) => this.descargar(blob, 'estudiantes.pdf'),
      error: (err) => this.mostrarError(err)
    });
  }

  exportarExcel(): void {
    this.service.exportarExcel().subscribe({
      next: (blob) => this.descargar(blob, 'estudiantes.xlsx'),
      error: (err) => this.mostrarError(err)
    });
  }

  private descargar(blob: Blob, nombre: string): void {
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = nombre;
    a.click();
    URL.revokeObjectURL(url);
  }
}
