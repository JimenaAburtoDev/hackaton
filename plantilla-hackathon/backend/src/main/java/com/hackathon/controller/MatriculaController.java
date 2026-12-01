package com.hackathon.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// ADAPTAR: consulta con JOINs (lee la vista vw_matricula_detalle del script SQL)
@RestController
@RequestMapping("/api/matriculas")
@Tag(name = "Matriculas (JOIN)")
public class MatriculaController {

    private final JdbcTemplate jdbc;

    public MatriculaController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Operation(summary = "Detalle de matriculas (JOIN estudiante + grado + matricula)")
    @GetMapping
    public List<Map<String, Object>> listar() {
        return jdbc.queryForList("SELECT * FROM vw_matricula_detalle ORDER BY id_matricula");
    }
}
