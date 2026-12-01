package com.eval.app.service;

import com.eval.app.exception.NotFoundException;
import com.eval.app.model.Categoria;
import com.eval.app.repository.CategoriaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository repo;

    public CategoriaService(CategoriaRepository repo) {
        this.repo = repo;
    }

    public List<Categoria> listar(Boolean estado) {
        return repo.findByEstadoOrderByIdAsc(estado);
    }

    public Categoria obtener(Integer id) {
        return repo.findById(id).orElseThrow(() -> new NotFoundException("Categoria no encontrada: " + id));
    }

    @Transactional
    public Categoria registrar(Categoria c) {
        c.setId(null);
        c.setEstado(true);
        return repo.save(c);
    }

    @Transactional
    public Categoria actualizar(Integer id, Categoria datos) {
        Categoria c = obtener(id);
        c.setNombre(datos.getNombre());
        return repo.save(c);
    }

    @Transactional
    public Categoria cambiarEstado(Integer id, boolean estado) {
        Categoria c = obtener(id);
        c.setEstado(estado);
        return repo.save(c);
    }
}
