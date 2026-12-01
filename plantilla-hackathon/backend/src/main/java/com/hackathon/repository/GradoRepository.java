package com.hackathon.repository;

import com.hackathon.model.Grado;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GradoRepository extends JpaRepository<Grado, Integer> {
    List<Grado> findByEstadoOrderByNombreAsc(Boolean estado);
}
