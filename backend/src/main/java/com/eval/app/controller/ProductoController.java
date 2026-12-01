package com.eval.app.controller;

import com.eval.app.model.Producto;
import com.eval.app.service.ProductoService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoService service;

    public ProductoController(ProductoService service) {
        this.service = service;
    }

    @GetMapping
    public List<Producto> listar() {
        return service.listar(true);
    }

    @GetMapping("/eliminados")
    public List<Producto> eliminados() {
        return service.listar(false);
    }

    @GetMapping("/{id}")
    public Producto obtener(@PathVariable Integer id) {
        return service.obtener(id);
    }

    @PostMapping
    public ResponseEntity<Producto> registrar(@Valid @RequestBody Producto p) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrar(p));
    }

    @PutMapping("/{id}")
    public Producto actualizar(@PathVariable Integer id, @Valid @RequestBody Producto p) {
        return service.actualizar(id, p);
    }

    /** Eliminacion logica (estado = 0) */
    @DeleteMapping("/{id}")
    public Producto eliminar(@PathVariable Integer id) {
        return service.cambiarEstado(id, false);
    }

    /** Restauracion (estado = 1) */
    @PatchMapping("/{id}/restaurar")
    public Producto restaurar(@PathVariable Integer id) {
        return service.cambiarEstado(id, true);
    }

    /** Importar CSV o Excel. Columnas: nombre | precio | idCategoria (fila 1 = encabezado) */
    @PostMapping(value = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> importar(@RequestParam("file") MultipartFile file) {
        return service.importar(file);
    }

    @GetMapping("/exportar/pdf")
    public ResponseEntity<byte[]> exportarPdf() {
        return descarga(service.exportarPdf(), "productos.pdf", MediaType.APPLICATION_PDF);
    }

    @GetMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportarExcel() {
        return descarga(service.exportarExcel(), "productos.xlsx",
                MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }

    private ResponseEntity<byte[]> descarga(byte[] data, String nombre, MediaType tipo) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(tipo);
        h.setContentDisposition(ContentDisposition.attachment().filename(nombre).build());
        h.setContentLength(data.length);
        return new ResponseEntity<>(data, h, HttpStatus.OK);
    }
}
