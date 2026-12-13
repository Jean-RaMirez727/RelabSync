# RelabSync · Préstamo y reserva de equipos tecnológicos

Aplicación web para consultar unidades de equipo de laboratorio universitario (laptops, proyectores, kits…)
y gestionar solicitudes desde la reserva hasta la devolución. Proyecto de equipo de la Unit 5.

**Alcance:** catálogo de unidades identificables, login/logout con cuentas sintéticas, solicitudes
(crear, cancelar, aprobar, rechazar, entregar, devolver), disponibilidad por periodo, listado/búsqueda/filtros según perfil.
**Fuera de alcance:** OAuth2, SSO, MFA, restablecimiento por correo, correo, registro público, pagos, notificaciones, nube, APIs externas.

> **Datos:** todo es ficticio/sintético. No ingrese datos personales reales en ninguna parte del sistema.

## Arquitectura

| Capa | Tecnología | Carpeta |
|---|---|---|
| Frontend (SPA) | React + TypeScript + Vite | `frontend/` |
| Backend (API REST) | Java, Spring Boot, Spring Security, Maven | `backend/` |
| Datos | PostgreSQL 17 + Flyway | `backend/src/main/resources/db/migration` |

**Backend: arquitectura hexagonal** (`domain` → `application` → `ports` → `adapters`; las dependencias apuntan al dominio):

- `domain`: reglas puras (periodos, traslapes, transiciones, vencimiento) sin Spring, JPA ni reloj. **Functional Core**.
- `application`: casos de uso (`SolicitudService`, `CatalogoService`) que coordinan el dominio mediante puertos.
- `ports.out`: interfaces de repositorio.
- `adapters`: **Imperative Shell**: controladores REST (`in.web`), persistencia JPA (`out.persistence`), seguridad y configuración (`config`).

**Frontend** (`frontend/src`): `api/` (cliente HTTP, servicios y tipos), `auth/` (contexto de sesión), `components/` (Login, Catálogo, Solicitudes).
El frontend no contiene reglas de negocio: oculta botones según estado/perfil solo por comodidad; **el backend valida todo**.

### Seguridad (resumen)

- **Sesión server-side**: cookie `JSESSIONID` (la gestiona el navegador; React no la lee).
- **Autenticación**: `POST /api/auth/login` (form-urlencoded) y `POST /api/auth/logout`, con Spring Security. Contraseñas con `BCryptPasswordEncoder`.
- **Autorización**: perfiles `SOLICITANTE` y `LABORATORISTA` (`@PreAuthorize`). El propietario de una solicitud lo deriva el servidor de la sesión; el cliente nunca envía un `userId`.
- **CSRF activo**: toda petición `POST/PUT/PATCH/DELETE` (incluidos login y logout) necesita el encabezado con un token vigente.
  El cliente HTTP (`frontend/src/api/cliente.ts`) pide `GET /api/csrf` **justo antes de cada mutación** y no lo guarda, porque login y logout lo renuevan.
- **401** = anónimo o credenciales incorrectas; **403** = perfil sin permiso o token CSRF ausente/inválido. El frontend muestra los mensajes `{"error": "..."}` del backend.
- **Nada sensible en `localStorage`/`sessionStorage`.** El usuario actual vive solo en memoria de React y se recupera con `GET /api/auth/me`.
- **Mismo origen**: en desarrollo Vite reenvía `/api` a `http://localhost:8080` (proxy), así no se necesita CORS.

Contrato completo de la API: [`docs/api-frontend.md`](docs/api-frontend.md).

## Prerrequisitos

- JDK 21 (o la versión indicada en `backend/pom.xml`) — Maven no hace falta instalarlo: se usa `mvnw`.
- Docker (PostgreSQL de desarrollo y pruebas con Testcontainers).
- Node.js 20+ y npm.

## Configuración

PostgreSQL de desarrollo (credenciales **sintéticas** en `backend/compose.yaml`):

```bash
cd backend
docker compose up -d
```

La conexión por defecto es `jdbc:postgresql://localhost:5432/prestamos` (usuario `prestamos`). Se puede sobrescribir con
las variables `DB_URL`, `DB_USER`, `DB_PASSWORD`. Flyway crea el esquema, 8 unidades de demostración y las cuentas sintéticas al arrancar.

### Cuentas de demostración

| Usuario | Perfil | Contraseña |
|---|---|---|
| `solicitante1`, `solicitante2` | SOLICITANTE | `password` |
| `laboratorista1` | LABORATORISTA | `password` |

Son cuentas ficticias, solo para desarrollo; en la base se guardan con hash BCrypt, nunca en texto plano.

## Ejecución

```bash
# 1) Backend (puerto 8080)
cd backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run

# 2) Frontend (puerto 5173) — en otra terminal
cd frontend
npm install
npm run dev
```

Abrir <http://localhost:5173>. Comprobación rápida del backend: <http://localhost:8080/api/health> → `OK`.

## Pruebas

```bash
# Backend (necesita Docker encendido: PostgreSQL aislado con Testcontainers)
cd backend
./mvnw test

# Frontend
cd frontend
npm run typecheck      # verificación de tipos TypeScript
npm run build          # compila para producción
```

Niveles de prueba del backend: unitarias del dominio (sin framework ni DB), casos de uso con repositorios en memoria,
integración de adaptadores contra PostgreSQL de prueba, web/autorización (401/403/propiedad), seguridad integrada
(login, `PasswordEncoder`, sesión, CSRF) y smoke integrado (`GET /api/health` + ciclo reserva → aprobación → entrega → devolución).
Los fakes en memoria **no** prueban PostgreSQL, y las pruebas con usuario simulado **no** prueban login ni hashing reales.
Las pruebas de UI no están incluidas (son opcionales).

## Límites conocidos

- La solicitud no guarda el campo opcional «motivo» (FR-02), y el backend solo expone marcas de tiempo de creación, entrega y devolución.
- Las pruebas automáticas de interfaz no están incluidas.
- Sin despliegue en la nube (no se exige).
