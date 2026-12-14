package com.foro.publicaciones.service;

import com.foro.publicaciones.dto.CategoriaRequest;
import com.foro.publicaciones.exception.ConflictoException;
import com.foro.publicaciones.exception.RecursoNoEncontradoException;
import com.foro.publicaciones.model.Categoria;
import com.foro.publicaciones.repository.CategoriaRepository;
import com.foro.publicaciones.repository.TemaRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
public class CategoriaServiceImpl implements CategoriaService {

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private TemaRepository temaRepository;

    @Override
    public List<Categoria> getAllCategorias() {
        return categoriaRepository.findAll();
    }

    @Override
    public Categoria getCategoriaById(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoria con id " + id));
    }

    @Override
    @Transactional
    public Categoria createCategoria(CategoriaRequest datos) {
        if (categoriaRepository.existsByNombreIgnoreCase(datos.nombre())) {
            throw new ConflictoException("Ya existe la categoria " + datos.nombre());
        }
        Categoria categoria = new Categoria();
        categoria.setNombre(datos.nombre());
        categoria.setDescripcion(datos.descripcion());
        categoria.setIcono(datos.icono());
        Categoria guardada = categoriaRepository.save(categoria);
        log.info("Categoria creada: id={}, nombre={}", guardada.getId(), guardada.getNombre());
        return guardada;
    }

    @Override
    @Transactional
    public Categoria updateCategoria(Long id, CategoriaRequest datos) {
        Categoria categoria = getCategoriaById(id);
        if (categoriaRepository.existsByNombreIgnoreCaseAndIdNot(datos.nombre(), id)) {
            throw new ConflictoException("Ya existe la categoria " + datos.nombre());
        }
        categoria.setNombre(datos.nombre());
        categoria.setDescripcion(datos.descripcion());
        categoria.setIcono(datos.icono());
        log.info("Categoria actualizada: id={}, nombre={}", id, datos.nombre());
        return categoria;
    }

    @Override
    @Transactional
    public void deleteCategoria(Long id) {
        Categoria categoria = getCategoriaById(id);
        if (temaRepository.existsByCategoriaId(id)) {
            throw new ConflictoException("No se puede eliminar la categoria " + categoria.getNombre()
                    + " porque tiene temas publicados");
        }
        categoriaRepository.delete(categoria);
        log.info("Categoria eliminada: id={}, nombre={}", id, categoria.getNombre());
    }
}
