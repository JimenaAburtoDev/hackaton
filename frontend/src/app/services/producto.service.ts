import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Producto, ProductoRequest } from '../models/modelos';

@Injectable({ providedIn: 'root' })
export class ProductoService {
  private http = inject(HttpClient);
  private base = '/api/productos';

  listar(): Observable<Producto[]> {
    return this.http.get<Producto[]>(this.base);
  }

  eliminados(): Observable<Producto[]> {
    return this.http.get<Producto[]>(`${this.base}/eliminados`);
  }

  registrar(p: ProductoRequest): Observable<Producto> {
    return this.http.post<Producto>(this.base, p);
  }

  actualizar(id: number, p: ProductoRequest): Observable<Producto> {
    return this.http.put<Producto>(`${this.base}/${id}`, p);
  }

  eliminar(id: number): Observable<Producto> {
    return this.http.delete<Producto>(`${this.base}/${id}`);
  }

  restaurar(id: number): Observable<Producto> {
    return this.http.patch<Producto>(`${this.base}/${id}/restaurar`, {});
  }

  importar(file: File): Observable<{ importados: number; mensaje: string }> {
    const fd = new FormData();
    fd.append('file', file);
    return this.http.post<{ importados: number; mensaje: string }>(`${this.base}/importar`, fd);
  }

  exportarPdf(): Observable<Blob> {
    return this.http.get(`${this.base}/exportar/pdf`, { responseType: 'blob' });
  }

  exportarExcel(): Observable<Blob> {
    return this.http.get(`${this.base}/exportar/excel`, { responseType: 'blob' });
  }
}
