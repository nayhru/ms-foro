-- =============================================================
-- Sumativa 3 - Migracion de ms-foro: tabla LENA_TEMA e ICONO de categoria
-- "Echar lena" equivale a un me gusta sobre un tema.
-- Es incremental: no borra datos. Ejecutar una sola vez sobre
-- una base que ya tiene el script_ms_foro.sql aplicado.
-- ID_USUARIO corresponde a un usuario de ms-usuarios (sin FK).
-- =============================================================

CREATE TABLE LENA_TEMA (
    ID_TEMA    NUMBER(19) NOT NULL,
    ID_USUARIO NUMBER(19) NOT NULL,
    FECHA      TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT PK_LENA_TEMA PRIMARY KEY (ID_TEMA, ID_USUARIO),
    CONSTRAINT FK_LENA_TEMA FOREIGN KEY (ID_TEMA) REFERENCES TEMA (ID_TEMA) ON DELETE CASCADE
);

CREATE INDEX IX_LENA_USUARIO ON LENA_TEMA (ID_USUARIO);

COMMIT;

-- Icono de Bootstrap Icons por categoria (lo muestra el front)
ALTER TABLE CATEGORIA ADD (ICONO VARCHAR2(40 CHAR));

UPDATE CATEGORIA SET ICONO = CASE NOMBRE
    WHEN 'Tecnologia'       THEN 'bi-cpu'
    WHEN 'Videojuegos'      THEN 'bi-controller'
    WHEN 'Musica'           THEN 'bi-music-note-beamed'
    WHEN 'Cine y Series'    THEN 'bi-film'
    WHEN 'Deportes'         THEN 'bi-trophy'
    WHEN 'Vida Estudiantil' THEN 'bi-mortarboard'
    ELSE 'bi-chat-square-text' END
WHERE ICONO IS NULL;

COMMIT;

-- Lena de ejemplo para que se vean los cuatro niveles de fuego.
-- Carga unica sobre la base compartida: busca los ids reales de los usuarios por nombre.
-- Incendio (15)
INSERT INTO LENA_TEMA (ID_TEMA, ID_USUARIO)
SELECT t.ID_TEMA, u.ID_USUARIO FROM TEMA t CROSS JOIN USUARIO u
WHERE t.TITULO = 'Que lenguaje aprender primero en 2026'
  AND u.NOMBRE_USUARIO IN ('admin', 'moderador', 'diego.soto', 'javiera.munoz', 'matias.gonzalez', 'sofia.herrera', 'benjamin.silva', 'antonia.morales', 'tomas.reyes', 'fernanda.castro', 'vicente.araya', 'isidora.pizarro', 'martin.vargas', 'catalina.nunez', 'joaquin.espinoza')
  AND NOT EXISTS (SELECT 1 FROM LENA_TEMA l WHERE l.ID_TEMA = t.ID_TEMA AND l.ID_USUARIO = u.ID_USUARIO);
-- Hoguera (8)
INSERT INTO LENA_TEMA (ID_TEMA, ID_USUARIO)
SELECT t.ID_TEMA, u.ID_USUARIO FROM TEMA t CROSS JOIN USUARIO u
WHERE t.TITULO = 'Mejores juegos cooperativos para jugar en pareja'
  AND u.NOMBRE_USUARIO IN ('admin', 'moderador', 'camila.rojas', 'javiera.munoz', 'matias.gonzalez', 'sofia.herrera', 'benjamin.silva', 'antonia.morales')
  AND NOT EXISTS (SELECT 1 FROM LENA_TEMA l WHERE l.ID_TEMA = t.ID_TEMA AND l.ID_USUARIO = u.ID_USUARIO);
-- Fogata (4)
INSERT INTO LENA_TEMA (ID_TEMA, ID_USUARIO)
SELECT t.ID_TEMA, u.ID_USUARIO FROM TEMA t CROSS JOIN USUARIO u
WHERE t.TITULO = 'Tecnicas de estudio para semanas de pruebas'
  AND u.NOMBRE_USUARIO IN ('admin', 'diego.soto', 'tomas.reyes', 'fernanda.castro')
  AND NOT EXISTS (SELECT 1 FROM LENA_TEMA l WHERE l.ID_TEMA = t.ID_TEMA AND l.ID_USUARIO = u.ID_USUARIO);
-- Brasa (1)
INSERT INTO LENA_TEMA (ID_TEMA, ID_USUARIO)
SELECT t.ID_TEMA, u.ID_USUARIO FROM TEMA t CROSS JOIN USUARIO u
WHERE t.TITULO = 'Series recomendadas para ver este fin de semana'
  AND u.NOMBRE_USUARIO IN ('camila.rojas')
  AND NOT EXISTS (SELECT 1 FROM LENA_TEMA l WHERE l.ID_TEMA = t.ID_TEMA AND l.ID_USUARIO = u.ID_USUARIO);

COMMIT;
