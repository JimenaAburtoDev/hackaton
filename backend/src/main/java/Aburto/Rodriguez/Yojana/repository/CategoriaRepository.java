package com.eval.app.repository;

import com.eval.app.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {
    List<Categoria> findByEstadoOrderByIdAsc(Boolean estado);
}
