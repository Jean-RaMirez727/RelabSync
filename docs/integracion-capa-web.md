# Integración del núcleo con la capa web (para el Integrante 2)

Este documento explica cómo usar el núcleo y la persistencia (Integrante 1) desde los controladores,
Spring Security y las pruebas web (Integrante 2).

## 1. Qué está listo

| Capa | Paquete | Estado |
|---|---|---|
| Dominio (reglas puras) | `domain` | Listo + pruebas unitarias |
| Casos de uso | `application` | Listo + pruebas con fakes |
| Puertos de salida | `ports.out` | Listo |
| Persistencia JPA + PostgreSQL + Flyway | `adapters.out.persistence`, `db/migration` | Listo + pruebas con Testcontainers |
| Beans de casos de uso | `adapters.config.CasosDeUsoConfig` | Listo |
| Controladores REST, seguridad, CSRF | `adapters.in.web`, `adapters.config` | **Pendiente (Integrante 2)** |

## 2. Servicios que se inyectan en los controladores

```java
@RestController
@RequestMapping("/api/solicitudes")
class SolicitudController {
    private final SolicitudService service;
    SolicitudController(SolicitudService service) { this.service = service; }
}
```

### `SolicitudService`

| Método | Perfil | Notas |
|---|---|---|
| `crear(usuario, unidadId, periodo)` | SOLICITANTE | Valida unidad operativa y préstamos vencidos |
| `listarPropias(usuario, filtro)` | SOLICITANTE | Solo las del usuario |
| `obtenerPropia(id, usuario)` | SOLICITANTE | Ajena → `RecursoNoEncontradoException` |
| `cancelarPropia(id, usuario)` | SOLICITANTE | Ajena → `RecursoNoEncontradoException` |
| `listarTodas(filtro)` | LABORATORISTA | Todas |
| `obtener(id)` | LABORATORISTA | |
| `aprobar(id)` / `rechazar(id)` | LABORATORISTA | `aprobar` valida traslape |
| `entregar(id)` / `devolver(id)` | LABORATORISTA | `entregar` valida unidad operativa |

### `CatalogoService`

| Método | Perfil |
|---|---|
| `listar()`, `obtener(id)`, `estaDisponible(unidadId, periodo)` | Ambos |
| `registrar(codigo, nombre, categoria)`, `actualizar(...)`, `cambiarEstado(id, estado)` | LABORATORISTA |

## 3. Reglas obligatorias para la capa web

1. **`usuario` sale SIEMPRE de la sesión**: `authentication.getName()` o `@AuthenticationPrincipal`.
   Nunca de un `userId`/`solicitante` del JSON, la URL o un parámetro.
2. **El nombre de usuario es el `solicitante`** guardado en la base. Las cuentas sintéticas
   (p. ej. `solicitante1`, `laboratorista1`) deben ser las mismas que se usen en las pruebas.
3. **Transacciones**: poner `@Transactional` en los métodos de controlador que cambian estado
   (los casos de uso no conocen Spring).
4. **Filtros**: construir `FiltroSolicitudes(estado, unidadId, solicitante, desde, hasta)`;
   cualquier campo `null` no filtra. Para el SOLICITANTE ignorar el filtro `solicitante`.

## 4. Traducción de errores a HTTP (`@RestControllerAdvice`)

| Excepción | HTTP | Cuándo |
|---|---|---|
| `ReglaNegocioException` | **409 Conflict** | Transición inválida, traslape, unidad fuera de servicio, préstamo vencido, código duplicado |
| `DataIntegrityViolationException` | **409 Conflict** | La base rechazó un traslape simultáneo o un código duplicado |
| `RecursoNoEncontradoException` | **404 Not Found** | No existe o no es del usuario (no revelar cuál) |
| Errores de validación (`@Valid`) | **400 Bad Request** | JSON incompleto o fechas mal formadas |
| (Spring Security) | **401 / 403** | Anónimo / perfil equivocado |

Devolver siempre el mensaje de la excepción en el cuerpo (p. ej. `{"error": "..."}`): son mensajes claros en español.

## 5. Datos y entorno

- Base de desarrollo: `cd backend && docker compose up -d` (credenciales sintéticas en `compose.yaml`).
- Flyway: `V1__esquema_inicial.sql` (tablas), `V2__catalogo_demo.sql` (8 unidades sintéticas, `LAP-003` fuera de servicio).
- **Usuarios**: no hay tabla de usuarios todavía; la crea el Integrante 2 en `V3__usuarios.sql`
  (contraseñas con hash BCrypt, nunca en texto plano).
- Pruebas: `mvnw test` necesita Docker en ejecución (Testcontainers).

## 6. Pendiente en conjunto

- Smoke test HTTP: `GET /api/health` y ciclo reserva → aprobación → entrega → devolución contra PostgreSQL de prueba.
  El ciclo ya está probado a nivel de servicios en `CicloPrestamoPostgresTest`; falta la versión HTTP con login y CSRF.
