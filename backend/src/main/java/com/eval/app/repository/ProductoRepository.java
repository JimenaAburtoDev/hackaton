package com.eval.app.repository;

import com.eval.app.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {
    List<Producto> findByEstadoOrderByIdAsc(Boolean estado);
}
