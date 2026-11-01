package com.foro.publicaciones.repository;

import com.foro.publicaciones.model.Tema;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TemaRepository extends JpaRepository<Tema, Long> {

    // Cada filtro es opcional: si llega vacio no se aplica
    @Query("""
            SELECT t FROM Tema t JOIN FETCH t.categoria c
            WHERE (:categoriaId IS NULL OR c.id = :categoriaId)
              AND (:autor IS NULL OR LOWER(t.autor) = LOWER(:autor))
              AND (:texto IS NULL
                   OR LOWER(t.titulo) LIKE LOWER(CONCAT('%', :texto, '%'))
                   OR LOWER(t.contenido) LIKE LOWER(CONCAT('%', :texto, '%')))
            ORDER BY t.fechaCreacion DESC
            """)
    List<Tema> buscar(@Param("categoriaId") Long categoriaId, @Param("autor") String autor, @Param("texto") String texto);

    boolean existsByCategoriaId(Long categoriaId);

    @EntityGraph(attributePaths = "categoria")
    List<Tema> findTop5ByOrderByFechaCreacionDesc();
}
