import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Categoria, Producto, ProductoRequest } from '../models/modelos';
import { CategoriaService } from '../services/categoria.service';
import { ProductoService } from '../services/producto.service';

@Component({
  selector: 'app-producto',
  standalone: true,
  imports: [ReactiveFormsModule, DatePipe, DecimalPipe],
  template: `
    @if (mensaje) {
      <div class="alerta ok">{{ mensaje }}</div>
    }
    @if (error) {
      <div class="alerta error">{{ error }}</div>
    }

    <section class="panel">
      <h2>{{ editandoId === null ? 'Registrar producto' : 'Editar producto #' + editandoId }}</h2>
      <form [formGroup]="form" (ngSubmit)="guardar()" novalidate>
        <div class="campo">
          <label for="nombre">Nombre</label>
          <input id="nombre" type="text" formControlName="nombre" maxlength="150">
          @if (invalido('nombre')) {
            <small class="msg">
              @if (form.controls.nombre.hasError('required')) { El nombre es obligatorio. }
              @if (form.controls.nombre.hasError('maxlength')) { Maximo 150 caracteres. }
            </small>
          }
        </div>

        <div class="campo">
          <label for="precio">Precio</label>
          <input id="precio" type="number" step="0.01" formControlName="precio">
          @if (invalido('precio')) {
            <small class="msg">
              @if (form.controls.precio.hasError('required')) { El precio es obligatorio. }
              @if (form.controls.precio.hasError('min')) { El precio no puede ser negativo. }
            </small>
          }
        </div>

        <div class="campo">
          <label for="categoria">Categoria</label>
          <select id="categoria" formControlName="idCategoria">
            <option [ngValue]="null" disabled>Seleccione una categoria</option>
            @for (c of categorias; track c.id) {
              <option [ngValue]="c.id">{{ c.nombre }}</option>
            }
          </select>
          @if (invalido('idCategoria')) {
            <small class="msg">Debe seleccionar una categoria.</small>
          }
        </div>

        <div class="acciones">
          <button type="submit" class="primario">{{ editandoId === null ? 'Registrar' : 'Guardar cambios' }}</button>
          @if (editandoId !== null) {
            <button type="button" (click)="cancelar()">Cancelar</button>
          }
        </div>
      </form>
    </section>

    <section class="panel">
      <h2>Importar y exportar</h2>
      <div class="acciones">
        <input #archivo type="file" accept=".csv,.xlsx,.xls">
        <button type="button" (click)="importar(archivo)">Importar CSV / Excel</button>
        <button type="button" (click)="exportarPdf()">Exportar PDF</button>
        <button type="button" (click)="exportarExcel()">Exportar Excel</button>
      </div>
      <small>Columnas del archivo: nombre | precio | idCategoria (la fila 1 es el encabezado).</small>
    </section>

    <section class="panel">
      <div class="pestanas">
        <button type="button" [class.activa]="vista === 'activos'" (click)="cambiarVista('activos')">Activos</button>
        <button type="button" [class.activa]="vista === 'eliminados'" (click)="cambiarVista('eliminados')">Eliminados</button>
      </div>

      <table>
        <thead>
          <tr>
            <th>ID</th><th>Nombre</th><th>Categoria</th><th>Precio</th><th>Fecha registro</th><th>Acciones</th>
          </tr>
        </thead>
        <tbody>
          @for (p of productos; track p.id) {
            <tr>
              <td>{{ p.id }}</td>
              <td>{{ p.nombre }}</td>
              <td>{{ p.categoria.nombre }}</td>
              <td>{{ p.precio | number: '1.2-2' }}</td>
              <td>{{ p.fechaReg | date: 'dd/MM/yyyy HH:mm' }}</td>
              <td class="acciones">
                @if (vista === 'activos') {
                  <button type="button" (click)="editar(p)">Editar</button>
                  <button type="button" class="peligro" (click)="eliminar(p)">Eliminar</button>
                } @else {
                  <button type="button" (click)="restaurar(p)">Restaurar</button>
                }
              </td>
            </tr>
          } @empty {
            <tr><td colspan="6" class="vacio">No hay registros.</td></tr>
          }
        </tbody>
      </table>
    </section>
  `
})
export class ProductoComponent implements OnInit {
  private fb = inject(FormBuilder);
  private productoService = inject(ProductoService);
  private categoriaService = inject(CategoriaService);

  productos: Producto[] = [];
  categorias: Categoria[] = [];
  vista: 'activos' | 'eliminados' = 'activos';
  editandoId: number | null = null;
  mensaje = '';
  error = '';

  form = this.fb.group({
    nombre: this.fb.nonNullable.control('', [Validators.required, Validators.maxLength(150)]),
    precio: this.fb.control<number | null>(null, [Validators.required, Validators.min(0)]),
    idCategoria: this.fb.control<number | null>(null, [Validators.required])
  });

  ngOnInit(): void {
    this.cargarCategorias();
    this.cargar();
  }

  invalido(campo: 'nombre' | 'precio' | 'idCategoria'): boolean {
    const c = this.form.controls[campo];
    return c.invalid && (c.touched || c.dirty);
  }

  cargarCategorias(): void {
    this.categoriaService.listar().subscribe({
      next: (data) => (this.categorias = data),
      error: (e: HttpErrorResponse) => this.fallo(e)
    });
  }

  cargar(): void {
    const peticion = this.vista === 'activos' ? this.productoService.listar() : this.productoService.eliminados();
    peticion.subscribe({
      next: (data) => (this.productos = data),
      error: (e: HttpErrorResponse) => this.fallo(e)
    });
  }

  cambiarVista(v: 'activos' | 'eliminados'): void {
    this.vista = v;
    this.limpiarAvisos();
    this.cargar();
  }

  guardar(): void {
    this.limpiarAvisos();
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const body: ProductoRequest = {
      nombre: v.nombre.trim(),
      precio: Number(v.precio),
      categoria: { id: Number(v.idCategoria) }
    };
    const id = this.editandoId;
    const peticion = id === null ? this.productoService.registrar(body) : this.productoService.actualizar(id, body);
    peticion.subscribe({
      next: () => {
        this.exito(id === null ? 'Registro creado correctamente.' : 'Registro actualizado correctamente.');
        this.cancelar();
        this.cargar();
      },
      error: (e: HttpErrorResponse) => this.fallo(e)
    });
  }

  editar(p: Producto): void {
    this.limpiarAvisos();
    this.editandoId = p.id;
    this.form.setValue({ nombre: p.nombre, precio: p.precio, idCategoria: p.categoria.id });
  }

  cancelar(): void {
    this.editandoId = null;
    this.form.reset();
  }

  eliminar(p: Producto): void {
    this.limpiarAvisos();
    if (!confirm('Eliminar "' + p.nombre + '"? Podra restaurarlo despues.')) return;
    this.productoService.eliminar(p.id).subscribe({
      next: () => {
        this.exito('Registro eliminado (eliminacion logica).');
        this.cargar();
      },
      error: (e: HttpErrorResponse) => this.fallo(e)
    });
  }

  restaurar(p: Producto): void {
    this.limpiarAvisos();
    this.productoService.restaurar(p.id).subscribe({
      next: () => {
        this.exito('Registro restaurado correctamente.');
        this.cargar();
      },
      error: (e: HttpErrorResponse) => this.fallo(e)
    });
  }

  importar(input: HTMLInputElement): void {
    this.limpiarAvisos();
    const file = input.files?.[0];
    if (!file) {
      this.error = 'Seleccione un archivo .csv o .xlsx antes de importar.';
      return;
    }
    this.productoService.importar(file).subscribe({
      next: (r) => {
        this.exito('Importacion exitosa: ' + r.importados + ' registros.');
        input.value = '';
        this.cargar();
      },
      error: (e: HttpErrorResponse) => this.fallo(e)
    });
  }

  exportarPdf(): void {
    this.limpiarAvisos();
    this.productoService.exportarPdf().subscribe({
      next: (blob) => this.descargar(blob, 'productos.pdf'),
      error: (e: HttpErrorResponse) => this.fallo(e)
    });
  }

  exportarExcel(): void {
    this.limpiarAvisos();
    this.productoService.exportarExcel().subscribe({
      next: (blob) => this.descargar(blob, 'productos.xlsx'),
      error: (e: HttpErrorResponse) => this.fallo(e)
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

  private exito(texto: string): void {
    this.mensaje = texto;
    this.error = '';
  }

  private fallo(e: HttpErrorResponse): void {
    this.mensaje = '';
    const detalle = e.error && typeof e.error === 'object' && 'message' in e.error ? String(e.error.message) : '';
    this.error = detalle || 'No se pudo completar la operacion (' + e.status + ').';
  }

  private limpiarAvisos(): void {
    this.mensaje = '';
    this.error = '';
  }
}
