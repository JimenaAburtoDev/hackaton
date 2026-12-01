package com.hackathon.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * ADAPTAR: segunda tabla maestra (solo lectura, sirve para llenar combos en Angular).
 * Ejemplos: Grado, Categoria, Especialidad, Departamento.
 */
@Entity
@Table(name = "grado")
public class Grado extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_grado")
    private Integer idGrado;

    @Column(name = "nombre", nullable = false, length = 50)
    private String nombre;

    @Column(name = "nivel", nullable = false, length = 20)
    private String nivel;

    public Integer getIdGrado() { return idGrado; }
    public void setIdGrado(Integer idGrado) { this.idGrado = idGrado; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getNivel() { return nivel; }
    public void setNivel(String nivel) { this.nivel = nivel; }
}
