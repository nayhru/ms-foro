package com.foro.publicaciones.service;

import com.foro.publicaciones.dto.CategoriaRequest;
import com.foro.publicaciones.model.Categoria;

import java.util.List;

public interface CategoriaService {

    List<Categoria> getAllCategorias();

    Categoria getCategoriaById(Long id);

    Categoria createCategoria(CategoriaRequest categoria);

    Categoria updateCategoria(Long id, CategoriaRequest categoria);

    void deleteCategoria(Long id);
}
