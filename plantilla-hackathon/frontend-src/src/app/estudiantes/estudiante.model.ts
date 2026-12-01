// ADAPTAR: los campos deben coincidir EXACTO con los atributos de la entidad Java
// (camelCase). Los 4 de auditoria + estado no se tocan.
export interface Estudiante {
  idEstudiante?: number;
  dni: string;
  nombres: string;
  apellidos: string;
  fechaNacimiento: string; // formato yyyy-MM-dd
  correo: string | null;
  telefono: string | null;

  // Auditoria (los llena el backend)
  estado?: boolean;
  fechaRegistro?: string;
  fechaActualizacion?: string | null;
  fechaEliminacion?: string | null;
  fechaRestauracion?: string | null;
}

export interface ResultadoImportacion {
  insertados: number;
  omitidos: number;
  errores: string[];
}
