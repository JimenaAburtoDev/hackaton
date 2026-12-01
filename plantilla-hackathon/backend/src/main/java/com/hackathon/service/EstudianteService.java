package com.hackathon.service;

import com.hackathon.exception.RecursoNoEncontradoException;
import com.hackathon.exception.ReglaNegocioException;
import com.hackathon.model.Estudiante;
import com.hackathon.repository.EstudianteRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class EstudianteService {

    // ADAPTAR: cantidad de columnas que trae el archivo CSV/Excel a importar
    private static final int NUM_COLUMNAS_IMPORT = 6;

    private final EstudianteRepository repo;
    private final Validator validator;

    public EstudianteService(EstudianteRepository repo, Validator validator) {
        this.repo = repo;
        this.validator = validator;
    }

    /** estado = true (activos), false (eliminados), null (todos) */
    public List<Estudiante> listar(Boolean estado) {
        if (estado == null) {
            return repo.findAll();
        }
        return repo.findByEstadoOrderByIdEstudianteAsc(estado);
    }

    public Estudiante obtener(Integer id) {
        return repo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estudiante no encontrado con id " + id));
    }

    @Transactional
    public Estudiante registrar(Estudiante datos) {
        // ADAPTAR: validar campo unico
        if (repo.existsByDni(datos.getDni())) {
            throw new ReglaNegocioException("Ya existe un estudiante con el DNI " + datos.getDni());
        }
        datos.setIdEstudiante(null);
        datos.setEstado(true);
        datos.setFechaRegistro(LocalDateTime.now());
        datos.setFechaActualizacion(null);
        datos.setFechaEliminacion(null);
        datos.setFechaRestauracion(null);
        return repo.save(datos);
    }

    @Transactional
    public Estudiante actualizar(Integer id, Estudiante datos) {
        Estudiante actual = obtener(id);
        if (!Boolean.TRUE.equals(actual.getEstado())) {
            throw new ReglaNegocioException("No se puede editar un registro eliminado. Restaurelo primero.");
        }
        if (repo.existsByDniAndIdEstudianteNot(datos.getDni(), id)) {
            throw new ReglaNegocioException("Ya existe otro estudiante con el DNI " + datos.getDni());
        }
        // ADAPTAR: copiar aqui cada campo editable de la entidad
        actual.setDni(datos.getDni());
        actual.setNombres(datos.getNombres());
        actual.setApellidos(datos.getApellidos());
        actual.setFechaNacimiento(datos.getFechaNacimiento());
        actual.setCorreo(datos.getCorreo());
        actual.setTelefono(datos.getTelefono());
        actual.setFechaActualizacion(LocalDateTime.now());
        return repo.save(actual);
    }

    /** Eliminacion LOGICA: no borra la fila. */
    @Transactional
    public Estudiante eliminar(Integer id) {
        Estudiante actual = obtener(id);
        if (!Boolean.TRUE.equals(actual.getEstado())) {
            throw new ReglaNegocioException("El registro ya se encuentra eliminado");
        }
        actual.setEstado(false);
        actual.setFechaEliminacion(LocalDateTime.now());
        return repo.save(actual);
    }

    @Transactional
    public Estudiante restaurar(Integer id) {
        Estudiante actual = obtener(id);
        if (Boolean.TRUE.equals(actual.getEstado())) {
            throw new ReglaNegocioException("El registro ya se encuentra activo");
        }
        actual.setEstado(true);
        actual.setFechaRestauracion(LocalDateTime.now());
        return repo.save(actual);
    }

    // ------------------------------------------------------------------
    // IMPORTACION CSV / EXCEL
    // Orden de columnas (ADAPTAR): dni, nombres, apellidos, fecha_nacimiento, correo, telefono
    // ------------------------------------------------------------------
    public Map<String, Object> importar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ReglaNegocioException("Debe seleccionar un archivo");
        }
        String nombre = archivo.getOriginalFilename() == null ? "" : archivo.getOriginalFilename().toLowerCase();
        List<String[]> filas;
        try {
            if (nombre.endsWith(".csv")) {
                filas = leerCsv(archivo);
            } else if (nombre.endsWith(".xlsx")) {
                filas = leerExcel(archivo);
            } else {
                throw new ReglaNegocioException("Formato no soportado. Use .csv o .xlsx");
            }
        } catch (IOException ex) {
            throw new ReglaNegocioException("No se pudo leer el archivo: " + ex.getMessage());
        }

        int insertados = 0;
        List<String> errores = new ArrayList<>();
        int numero = 0;
        for (String[] fila : filas) {
            numero++;
            try {
                Estudiante e = construirDesdeFila(fila);
                Set<ConstraintViolation<Estudiante>> violaciones = validator.validate(e);
                if (!violaciones.isEmpty()) {
                    throw new ReglaNegocioException(violaciones.stream()
                            .map(ConstraintViolation::getMessage)
                            .collect(Collectors.joining("; ")));
                }
                registrar(e);
                insertados++;
            } catch (Exception ex) {
                errores.add("Registro " + numero + ": " + ex.getMessage());
            }
        }

        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("insertados", insertados);
        resultado.put("omitidos", errores.size());
        resultado.put("errores", errores);
        return resultado;
    }

    // ADAPTAR: mapeo columna -> campo
    private Estudiante construirDesdeFila(String[] f) {
        Estudiante e = new Estudiante();
        String dni = col(f, 0);
        if (dni.matches("\\d{1,7}")) {
            dni = String.format("%8s", dni).replace(' ', '0'); // Excel pierde ceros a la izquierda
        }
        e.setDni(dni);
        e.setNombres(col(f, 1));
        e.setApellidos(col(f, 2));
        e.setFechaNacimiento(parsearFecha(col(f, 3)));
        e.setCorreo(vacioANulo(col(f, 4)));
        e.setTelefono(vacioANulo(col(f, 5)));
        return e;
    }

    private String col(String[] f, int i) {
        return (i < f.length && f[i] != null) ? f[i].trim() : "";
    }

    private String vacioANulo(String s) {
        return s.isEmpty() ? null : s;
    }

    private LocalDate parsearFecha(String s) {
        if (s.isEmpty()) {
            return null;
        }
        try {
            if (s.contains("/")) {
                return LocalDate.parse(s, DateTimeFormatter.ofPattern("d/M/yyyy"));
            }
            return LocalDate.parse(s);
        } catch (DateTimeParseException ex) {
            throw new ReglaNegocioException("Fecha invalida '" + s + "' (use yyyy-MM-dd o dd/MM/yyyy)");
        }
    }

    private List<String[]> leerCsv(MultipartFile archivo) throws IOException {
        List<String[]> filas = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {
            String linea = br.readLine(); // cabecera
            if (linea == null) {
                return filas;
            }
            if (linea.startsWith("\uFEFF")) {
                linea = linea.substring(1);
            }
            String separador = linea.contains(";") ? ";" : ",";
            while ((linea = br.readLine()) != null) {
                if (linea.isBlank()) {
                    continue;
                }
                filas.add(linea.split(separador, -1));
            }
        }
        return filas;
    }

    private List<String[]> leerExcel(MultipartFile archivo) throws IOException {
        List<String[]> filas = new ArrayList<>();
        DataFormatter formateador = new DataFormatter();
        try (Workbook libro = WorkbookFactory.create(archivo.getInputStream())) {
            Sheet hoja = libro.getSheetAt(0);
            for (int i = 1; i <= hoja.getLastRowNum(); i++) { // fila 0 = cabecera
                Row row = hoja.getRow(i);
                if (row == null) {
                    continue;
                }
                String[] fila = new String[NUM_COLUMNAS_IMPORT];
                boolean vacia = true;
                for (int c = 0; c < NUM_COLUMNAS_IMPORT; c++) {
                    Cell celda = row.getCell(c);
                    String valor = "";
                    if (celda != null) {
                        if (celda.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(celda)) {
                            valor = celda.getLocalDateTimeCellValue().toLocalDate().toString();
                        } else {
                            valor = formateador.formatCellValue(celda).trim();
                        }
                    }
                    if (!valor.isEmpty()) {
                        vacia = false;
                    }
                    fila[c] = valor;
                }
                if (!vacia) {
                    filas.add(fila);
                }
            }
        }
        return filas;
    }
}
