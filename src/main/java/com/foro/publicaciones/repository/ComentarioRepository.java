package com.foro.publicaciones.repository;

import com.foro.publicaciones.model.Comentario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ComentarioRepository extends JpaRepository<Comentario, Long> {

    List<Comentario> findByTemaIdOrderByFechaCreacionAsc(Long temaId);

    List<Comentario> findAllByOrderByFechaCreacionAsc();

    List<Comentario> findByUsuarioIdOrderByFechaCreacionAsc(Long usuarioId);
}
