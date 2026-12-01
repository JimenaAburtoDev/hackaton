package com.hackathon.controller;

import com.hackathon.model.Estudiante;
import com.hackathon.service.EstudianteService;
import com.hackathon.service.ExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// ADAPTAR: ruta (/api/estudiantes) y nombre del tag
@RestController
@RequestMapping("/api/estudiantes")
@Tag(name = "Estudiantes")
public class EstudianteController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final EstudianteService service;
    private final ExportService exportService;

    public EstudianteController(EstudianteService service, ExportService exportService) {
        this.service = service;
        this.exportService = exportService;
    }

    @Operation(summary = "Listar. estado=true (activos, por defecto), false (eliminados)")
    @GetMapping
    public List<Estudiante> listar(@RequestParam(name = "estado", defaultValue = "true") Boolean estado) {
        return service.listar(estado);
    }

    @Operation(summary = "Obtener por id")
    @GetMapping("/{id}")
    public Estudiante obtener(@PathVariable Integer id) {
        return service.obtener(id);
    }

    @Operation(summary = "Registrar")
    @PostMapping
    public ResponseEntity<Estudiante> registrar(@Valid @RequestBody Estudiante estudiante) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrar(estudiante));
    }

    @Operation(summary = "Editar")
    @PutMapping("/{id}")
    public Estudiante actualizar(@PathVariable Integer id, @Valid @RequestBody Estudiante estudiante) {
        return service.actualizar(id, estudiante);
    }

    @Operation(summary = "Eliminar (logico)")
    @DeleteMapping("/{id}")
    public Map<String, Object> eliminar(@PathVariable Integer id) {
        service.eliminar(id);
        return Map.of("mensaje", "Registro eliminado correctamente (eliminacion logica)");
    }

    @Operation(summary = "Restaurar un registro eliminado")
    @PatchMapping("/{id}/restaurar")
    public Map<String, Object> restaurar(@PathVariable Integer id) {
        service.restaurar(id);
        return Map.of("mensaje", "Registro restaurado correctamente");
    }

    @Operation(summary = "Importar desde CSV o Excel (.xlsx). Columnas: dni,nombres,apellidos,fecha_nacimiento,correo,telefono")
    @PostMapping(value = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> importar(@RequestParam("file") MultipartFile file) {
        return service.importar(file);
    }

    @Operation(summary = "Exportar registros activos a PDF")
    @GetMapping("/exportar/pdf")
    public ResponseEntity<byte[]> exportarPdf() {
        byte[] data = exportService.pdf(service.listar(true));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=estudiantes.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(data);
    }

    @Operation(summary = "Exportar registros activos a Excel")
    @GetMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportarExcel() {
        byte[] data = exportService.excel(service.listar(true));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=estudiantes.xlsx")
                .contentType(XLSX)
                .body(data);
    }
}
