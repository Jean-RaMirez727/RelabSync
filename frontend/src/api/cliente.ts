/**
 * Cliente HTTP.
 * - Rutas relativas (/api/...) → mismo origen gracias al proxy de Vite.
 * - Antes de CADA petición que cambia datos (POST/PUT/PATCH/DELETE), incluidos login y
 *   logout, se pide un token CSRF vigente. Nunca se guarda: ni en localStorage ni en memoria,
 *   porque login y logout lo renuevan y un token viejo daría 403.
 * - La sesión viaja en la cookie HttpOnly JSESSIONID; JavaScript no la toca.
 */
export class ApiError extends Error {
  constructor(public status: number, mensaje: string) {
    super(mensaje);
    this.name = 'ApiError';
  }
}

interface CsrfRespuesta { headerName: string; token: string; }

async function obtenerCsrf(): Promise<CsrfRespuesta> {
  const r = await fetch('/api/csrf', { credentials: 'same-origin', cache: 'no-store' });
  if (!r.ok) throw new ApiError(r.status, 'No se pudo obtener el token de seguridad (CSRF)');
  return (await r.json()) as CsrfRespuesta;
}

function mensajePorDefecto(status: number): string {
  switch (status) {
    case 401: return 'Sesión no iniciada o credenciales incorrectas';
    case 403: return 'No tiene permiso para realizar esta acción';
    case 404: return 'No encontrada';
    case 409: return 'La operación entra en conflicto con las reglas del sistema';
    default:  return `Error inesperado (${status})`;
  }
}

/** Evento para que la app vuelva al login si la sesión caduca en medio de una operación. */
export const EVENTO_SESION_EXPIRADA = 'relabsync:sesion-expirada';

export async function api<T>(
  url: string,
  opciones: RequestInit & { sinRedirigir401?: boolean } = {},
): Promise<T> {
  const { sinRedirigir401, ...init } = opciones;
  const metodo = (init.method ?? 'GET').toUpperCase();
  const headers = new Headers(init.headers);

  if (metodo !== 'GET' && metodo !== 'HEAD') {
    const csrf = await obtenerCsrf();
    headers.set(csrf.headerName, csrf.token);
  }
  if (init.body && !(init.body instanceof URLSearchParams)) {
    headers.set('Content-Type', 'application/json');
  }

  const r = await fetch(url, { ...init, headers, credentials: 'same-origin' });
  if (r.status === 204) return undefined as T;

  const datos = await r.json().catch(() => ({}));
  if (!r.ok) {
    if (r.status === 401 && !sinRedirigir401) {
      window.dispatchEvent(new Event(EVENTO_SESION_EXPIRADA));
    }
    const msg = typeof datos?.error === 'string' ? datos.error : mensajePorDefecto(r.status);
    throw new ApiError(r.status, msg);
  }
  return datos as T;
}

export function mensajeDeError(e: unknown): string {
  if (e instanceof ApiError) return e.message;
  if (e instanceof TypeError) return 'No se pudo conectar con el servidor. ¿Está el backend encendido?';
  return 'Ocurrió un error inesperado';
}
