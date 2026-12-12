# Contrato de la API para el frontend (Integrante 3)

Backend: Spring Boot en `http://localhost:8080`. Todas las rutas empiezan con `/api`.
Las respuestas son JSON. Los errores siempre tienen la forma `{"error": "mensaje en español"}`.

## 1. Levantar el backend

```bash
cd backend
docker compose up -d          # PostgreSQL de desarrollo
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Cuentas sintéticas (contraseña de todas: `password`):

| Usuario | Rol |
|---|---|
| `solicitante1`, `solicitante2` | SOLICITANTE |
| `laboratorista1` | LABORATORISTA |

## 2. Mismo origen con el proxy de Vite (obligatorio)

La sesión viaja en la cookie `JSESSIONID`. Para que el navegador la envíe sin configurar CORS,
React debe llamar a rutas relativas (`/api/...`) y Vite las reenvía al backend:

```ts
// frontend/vite.config.ts
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: { '/api': 'http://localhost:8080' },
  },
});
```

**Prohibido** guardar contraseñas, el `JSESSIONID` o el token CSRF en `localStorage`/`sessionStorage`.
El token CSRF se pide al servidor cuando se necesita.

## 3. Sesión y CSRF

Toda petición que cambia estado (`POST`, `PUT`, `PATCH`, `DELETE`), **incluidos login y logout**,
necesita el encabezado `X-CSRF-TOKEN` con un token vigente. Sin él → `403`.

- `GET /api/csrf` → `{"headerName": "X-CSRF-TOKEN", "token": "..."}` (público).
- El login y el logout **renuevan** el token: el anterior deja de servir.
  Por eso lo más simple y seguro es **pedirlo justo antes de cada mutación**.

Cliente mínimo recomendado:

```ts
// frontend/src/api/cliente.ts
async function tokenCsrf(): Promise<string> {
  const r = await fetch('/api/csrf', { credentials: 'same-origin' });
  return (await r.json()).token;
}

export class ApiError extends Error {
  constructor(public status: number, mensaje: string) { super(mensaje); }
}

export async function api<T>(url: string, opciones: RequestInit = {}): Promise<T> {
  const metodo = (opciones.method ?? 'GET').toUpperCase();
  const headers = new Headers(opciones.headers);
  if (metodo !== 'GET') headers.set('X-CSRF-TOKEN', await tokenCsrf());
  if (opciones.body && !(opciones.body instanceof URLSearchParams)) {
    headers.set('Content-Type', 'application/json');
  }
  const r = await fetch(url, { ...opciones, headers, credentials: 'same-origin' });
  if (r.status === 204) return undefined as T;
  const datos = await r.json().catch(() => ({}));
  if (!r.ok) throw new ApiError(r.status, datos.error ?? `Error ${r.status}`);
  return datos as T;
}

export const login = (username: string, password: string) =>
  api<Usuario>('/api/auth/login', { method: 'POST', body: new URLSearchParams({ username, password }) });

export const logout = () => api<void>('/api/auth/logout', { method: 'POST' });
export const usuarioActual = () => api<Usuario>('/api/auth/me');
```

## 4. Autenticación

| Método y ruta | Quién | Cuerpo | Respuesta |
|---|---|---|---|
| `POST /api/auth/login` | Público (+CSRF) | **form-urlencoded**: `username`, `password` | `200 {"username","rol"}` · `401` |
| `POST /api/auth/logout` | Con sesión (+CSRF) | — | `204` |
| `GET /api/auth/me` | Con sesión | — | `200 {"username","rol"}` · `401` si no hay sesión |
| `GET /api/health` | Público | — | `200 "OK"` |

Al cargar la app, llamar a `/api/auth/me`: si responde `401`, mostrar el login.

## 5. Catálogo de unidades

| Método y ruta | Rol | Cuerpo / parámetros | Respuesta |
|---|---|---|---|
| `GET /api/unidades` | Ambos | — | `Unidad[]` |
| `GET /api/unidades/{id}` | Ambos | — | `Unidad` |
| `GET /api/unidades/{id}/disponible?inicio=...&fin=...` | Ambos | fechas ISO | `true` / `false` |
| `POST /api/unidades` | LABORATORISTA | `{"codigo","nombre","categoria"}` | `201 Unidad` |
| `PUT /api/unidades/{id}` | LABORATORISTA | `{"codigo","nombre","categoria"}` | `Unidad` |
| `PATCH /api/unidades/{id}/estado` | LABORATORISTA | `{"estado": "OPERATIVA" \| "FUERA_DE_SERVICIO"}` | `Unidad` |

## 6. Solicitudes

**SOLICITANTE** (solo ve y cancela las suyas; el solicitante lo pone el servidor, nunca el cliente):

| Método y ruta | Cuerpo / parámetros | Respuesta |
|---|---|---|
| `POST /api/solicitudes` | `{"unidadId": 1, "periodo": {"inicio": "2026-12-20T08:00:00", "fin": "2026-12-20T12:00:00"}}` | `201 Solicitud` |
| `GET /api/solicitudes/mias` | filtros opcionales: `estado`, `unidadId`, `desde`, `hasta` | `Solicitud[]` |
| `GET /api/solicitudes/mias/{id}` | — | `Solicitud` · `404` si es ajena |
| `POST /api/solicitudes/mias/{id}/cancelar` | — | `Solicitud` |

**LABORATORISTA**:

| Método y ruta | Cuerpo / parámetros | Respuesta |
|---|---|---|
| `GET /api/solicitudes` | filtros opcionales: `estado`, `unidadId`, `solicitante` (texto parcial), `desde`, `hasta` | `Solicitud[]` |
| `GET /api/solicitudes/{id}` | — | `Solicitud` |
| `POST /api/solicitudes/{id}/aprobar` | — | `Solicitud` |
| `POST /api/solicitudes/{id}/rechazar` | — | `Solicitud` |
| `POST /api/solicitudes/{id}/entregar` | — | `Solicitud` |
| `POST /api/solicitudes/{id}/devolver` | — | `Solicitud` |

Fechas: ISO-8601 sin zona, `yyyy-MM-ddTHH:mm:ss`.

## 7. Tipos (TypeScript)

```ts
export type Rol = 'SOLICITANTE' | 'LABORATORISTA';
export interface Usuario { username: string; rol: Rol; }

export type EstadoUnidad = 'OPERATIVA' | 'FUERA_DE_SERVICIO';
export interface Unidad {
  id: number; codigo: string; nombre: string; categoria: string | null; estado: EstadoUnidad;
}

export type EstadoSolicitud =
  'PENDIENTE' | 'APROBADA' | 'RECHAZADA' | 'CANCELADA' | 'ENTREGADA' | 'DEVUELTA';
export interface Periodo { inicio: string; fin: string; }
export interface Solicitud {
  id: number; unidadId: number; solicitante: string; periodo: Periodo; estado: EstadoSolicitud;
  creadaEn: string; entregadaEn: string | null; devueltaEn: string | null;
}
```

Acciones disponibles según el estado (para mostrar u ocultar botones):

| Estado | SOLICITANTE | LABORATORISTA |
|---|---|---|
| PENDIENTE | Cancelar | Aprobar, Rechazar |
| APROBADA | Cancelar | Entregar |
| ENTREGADA | — | Devolver |
| RECHAZADA, CANCELADA, DEVUELTA | — | — |

Ocultar un botón es solo comodidad: **el backend valida todo igualmente**.

## 8. Códigos de error

| Código | Significado | Qué mostrar |
|---|---|---|
| 400 | Datos mal formados (p. ej. inicio ≥ fin) | El mensaje `error` |
| 401 | Sin sesión o credenciales incorrectas | Ir al login |
| 403 | Perfil sin permiso o token CSRF ausente/inválido | "No tiene permiso" |
| 404 | No existe o no es suya | "No encontrada" |
| 409 | Regla de negocio (traslape, transición inválida, fuera de servicio, préstamo vencido) | El mensaje `error` |
