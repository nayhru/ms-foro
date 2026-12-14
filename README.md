# ms-foro

Microservicio de búsqueda, visualización, publicación y comentarios de temas del **Sistema de Foros en Línea**.
Requiere los tokens emitidos por [ms-usuarios](../ms-usuarios) para las operaciones de escritura.

Tecnologías: Java 21, Spring Boot, Spring Data JPA, Spring Security (JWT), Oracle Database y Maven.
Puerto: `8082`.

## Estructura

```
src/main/java/com/foro/publicaciones
├── config       Seguridad, CORS y JWT
├── controller   Controladores REST
├── dto          Datos de entrada y salida, con sus validaciones
├── exception    Excepciones y manejo global de errores (@RestControllerAdvice)
├── model        Entidades JPA
├── repository   Repositorios JPA
└── service      Interfaces e implementaciones con la lógica de negocio
```

## Base de datos

Tablas `CATEGORIA`, `TEMA`, `COMENTARIO` y `LENA_TEMA`, definidas en `database/script_ms_foro.sql`.
Incluye 6 categorías (cada una con su ícono de Bootstrap Icons): Tecnología, Videojuegos, Música, Cine y Series,
Deportes y Vida Estudiantil, y leña de ejemplo para ver los cuatro niveles de fuego.

Sobre una base que ya existía, `database/migracion_sumativa3_ms_foro.sql` agrega `LENA_TEMA`, la columna `ICONO`
y la leña de ejemplo sin borrar datos.

`TEMA` y `COMENTARIO` guardan el id y el nombre del autor tomados del token. No hay llave foránea hacia `USUARIO`
porque cada microservicio administra sus propios datos.

## Roles

| Rol | Privilegios |
|---|---|
| ADMIN | Gestiona categorías y puede editar o eliminar cualquier contenido |
| MODERADOR | Puede editar o eliminar cualquier tema o comentario |
| USUARIO | Publica y comenta; solo edita o elimina su propio contenido |

## Endpoints

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| GET | `/api/temas?categoriaId=&autor=&texto=` | Público | Busca temas; los filtros son opcionales y combinables |
| GET | `/api/temas/recientes` | Público | Muestra los 5 temas más recientes |
| GET | `/api/temas/{id}` | Público | Muestra un tema con sus comentarios |
| GET | `/api/temas/{id}/comentarios` | Público | Lista los comentarios de un tema |
| POST | `/api/temas` | Con sesión | Publica un tema |
| PUT | `/api/temas/{id}` | Autor, MODERADOR o ADMIN | Actualiza un tema |
| DELETE | `/api/temas/{id}` | Autor, MODERADOR o ADMIN | Elimina un tema y sus comentarios |
| POST | `/api/temas/{id}/lena` | Con sesión | Echa leña (me gusta) al tema; si ya la había echado no se duplica |
| DELETE | `/api/temas/{id}/lena` | Con sesión | Retira la leña del usuario de la sesión |
| GET | `/api/comentarios?usuarioId=` | Público | Lista todos los comentarios, con filtro opcional por usuario |
| GET | `/api/comentarios/{id}` | Público | Obtiene un comentario |
| POST | `/api/comentarios` | Con sesión | Comenta un tema |
| PUT | `/api/comentarios/{id}` | Autor, MODERADOR o ADMIN | Actualiza un comentario |
| DELETE | `/api/comentarios/{id}` | Autor, MODERADOR o ADMIN | Elimina un comentario |
| GET | `/api/categorias`, `/api/categorias/{id}` | Público | Consulta categorías |
| POST | `/api/categorias` | ADMIN | Crea una categoría |
| PUT | `/api/categorias/{id}` | ADMIN | Actualiza una categoría |
| DELETE | `/api/categorias/{id}` | ADMIN | Elimina una categoría sin temas |

Las pruebas están en `postman/ms-foro.postman_collection.json`. Con `ms-usuarios` encendido, los logins de la primera carpeta guardan los tokens automáticamente.

## Configuración

Requisitos: JDK 21, una base Oracle Autonomous Database y su wallet.

1. Descomprime el wallet en la raíz del disco, por ejemplo `C:/Wallet_foro`. Las rutas con espacios fallan con `TNS_ADMIN`.
2. Ejecuta `database/script_ms_foro.sql` en la base de datos.
3. Copia `.env.example` como `.env` y completa la conexión. Este archivo no se sube a Git.
4. Levanta el servicio:

```bash
./mvnw spring-boot:run
```

Para correr las pruebas unitarias (no necesitan base de datos):

```bash
./mvnw test
```

## Docker

La imagen se construye en dos etapas (Maven y luego JRE 21) y no incluye el wallet ni el `.env`.

```bash
docker build -t ms-foro .
docker run -d --name ms-foro -p 8082:8082   --env-file .env   -e "DB_URL=jdbc:oracle:thin:@foro_tp?TNS_ADMIN=/app/wallet"   -v /ruta/al/Wallet_foro:/app/wallet:ro   ms-foro
```

En la nube el wallet se descarga desde un bucket S3 privado y las credenciales se leen desde AWS Secrets Manager.
