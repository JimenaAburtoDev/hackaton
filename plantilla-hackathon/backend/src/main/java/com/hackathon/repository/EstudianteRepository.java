package com.hackathon.repository;

import com.hackathon.model.Estudiante;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EstudianteRepository extends JpaRepository<Estudiante, Integer> {

    List<Estudiante> findByEstadoOrderByIdEstudianteAsc(Boolean estado);

    // ADAPTAR: campo unico del caso (dni, codigo, correo...)
    boolean existsByDni(String dni);

    boolean existsByDniAndIdEstudianteNot(String dni, Integer idEstudiante);
}
