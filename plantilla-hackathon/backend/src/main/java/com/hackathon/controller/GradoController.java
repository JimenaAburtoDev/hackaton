package com.hackathon.controller;

import com.hackathon.model.Grado;
import com.hackathon.repository.GradoRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// ADAPTAR: segunda maestra (solo listado, para combos)
@RestController
@RequestMapping("/api/grados")
@Tag(name = "Grados")
public class GradoController {

    private final GradoRepository repo;

    public GradoController(GradoRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Grado> listar() {
        return repo.findByEstadoOrderByNombreAsc(true);
    }
}
