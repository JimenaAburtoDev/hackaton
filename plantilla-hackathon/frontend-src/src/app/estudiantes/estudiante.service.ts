import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Estudiante, ResultadoImportacion } from './estudiante.model';

// Conexion con el backend mediante Services (HttpClient)
@Injectable({ providedIn: 'root' })
export class EstudianteService {
  // ADAPTAR: ruta del controlador. Es relativa: en desarrollo la resuelve proxy.conf.json
  // y en Docker la resuelve nginx (proxy hacia el backend).
  private readonly api = '/api/estudiantes';

  constructor(private http: HttpClient) {}

  listar(activos: boolean): Observable<Estudiante[]> {
    const params = new HttpParams().set('estado', String(activos));
    return this.http.get<Estudiante[]>(this.api, { params });
  }

  registrar(e: Estudiante): Observable<Estudiante> {
    return this.http.post<Estudiante>(this.api, e);
  }

  actualizar(id: number, e: Estudiante): Observable<Estudiante> {
    return this.http.put<Estudiante>(`${this.api}/${id}`, e);
  }

  eliminar(id: number): Observable<{ mensaje: string }> {
    return this.http.delete<{ mensaje: string }>(`${this.api}/${id}`);
  }

  restaurar(id: number): Observable<{ mensaje: string }> {
    return this.http.patch<{ mensaje: string }>(`${this.api}/${id}/restaurar`, {});
  }

  importar(archivo: File): Observable<ResultadoImportacion> {
    const datos = new FormData();
    datos.append('file', archivo);
    return this.http.post<ResultadoImportacion>(`${this.api}/importar`, datos);
  }

  exportarPdf(): Observable<Blob> {
    return this.http.get(`${this.api}/exportar/pdf`, { responseType: 'blob' });
  }

  exportarExcel(): Observable<Blob> {
    return this.http.get(`${this.api}/exportar/excel`, { responseType: 'blob' });
  }
}
