export interface Categoria {
  id: number;
  nombre: string;
  estado: boolean;
}

export interface Producto {
  id: number;
  nombre: string;
  precio: number;
  fechaReg: string;
  estado: boolean;
  categoria: Categoria;
}

export interface ProductoRequest {
  nombre: string;
  precio: number;
  categoria: { id: number };
}
