package com.eval.app.controller;

import com.eval.app.model.Categoria;
import com.eval.app.service.CategoriaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {

    private final CategoriaService service;

    public CategoriaController(CategoriaService service) {
        this.service = service;
    }

    @GetMapping
    public List<Categoria> listar() {
        return service.listar(true);
    }

    @GetMapping("/eliminadas")
    public List<Categoria> eliminadas() {
        return service.listar(false);
    }

    @GetMapping("/{id}")
    public Categoria obtener(@PathVariable Integer id) {
        return service.obtener(id);
    }

    @PostMapping
    public ResponseEntity<Categoria> registrar(@Valid @RequestBody Categoria c) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrar(c));
    }

    @PutMapping("/{id}")
    public Categoria actualizar(@PathVariable Integer id, @Valid @RequestBody Categoria c) {
        return service.actualizar(id, c);
    }

    @DeleteMapping("/{id}")
    public Categoria eliminar(@PathVariable Integer id) {
        return service.cambiarEstado(id, false);
    }

    @PatchMapping("/{id}/restaurar")
    public Categoria restaurar(@PathVariable Integer id) {
        return service.cambiarEstado(id, true);
    }
}
