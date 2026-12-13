import { api } from './cliente';
import type {
  AccionLab, FiltrosSolicitud, Periodo, Solicitud, Unidad, UnidadForm, Usuario, EstadoUnidad,
} from './tipos';

// --- Autenticación ---
export const login = (username: string, password: string) =>
  api<Usuario>('/api/auth/login', {
    method: 'POST',
    body: new URLSearchParams({ username, password }),
    sinRedirigir401: true,
  });
export const logout = () => api<void>('/api/auth/logout', { method: 'POST', sinRedirigir401: true });
export const usuarioActual = () => api<Usuario>('/api/auth/me', { sinRedirigir401: true });

// --- Catálogo ---
export const listarUnidades = () => api<Unidad[]>('/api/unidades');
export const disponibilidad = (id: number, p: Periodo) =>
  api<boolean>(`/api/unidades/${id}/disponible?` + new URLSearchParams({ inicio: p.inicio, fin: p.fin }));
export const registrarUnidad = (f: UnidadForm) =>
  api<Unidad>('/api/unidades', { method: 'POST', body: JSON.stringify(f) });
export const actualizarUnidad = (id: number, f: UnidadForm) =>
  api<Unidad>(`/api/unidades/${id}`, { method: 'PUT', body: JSON.stringify(f) });
export const cambiarEstadoUnidad = (id: number, estado: EstadoUnidad) =>
  api<Unidad>(`/api/unidades/${id}/estado`, { method: 'PATCH', body: JSON.stringify({ estado }) });

// --- Solicitudes ---
function query(f: FiltrosSolicitud): string {
  const p = new URLSearchParams();
  if (f.estado) p.set('estado', f.estado);
  if (f.unidadId) p.set('unidadId', String(f.unidadId));
  if (f.solicitante?.trim()) p.set('solicitante', f.solicitante.trim());
  if (f.desde) p.set('desde', f.desde);
  if (f.hasta) p.set('hasta', f.hasta);
  const s = p.toString();
  return s ? `?${s}` : '';
}

// El propietario NUNCA se envía: lo deriva el servidor desde la sesión.
export const crearSolicitud = (unidadId: number, periodo: Periodo) =>
  api<Solicitud>('/api/solicitudes', { method: 'POST', body: JSON.stringify({ unidadId, periodo }) });
export const listarMias = (f: FiltrosSolicitud) => api<Solicitud[]>('/api/solicitudes/mias' + query(f));
export const cancelarPropia = (id: number) =>
  api<Solicitud>(`/api/solicitudes/mias/${id}/cancelar`, { method: 'POST' });
export const listarTodas = (f: FiltrosSolicitud) => api<Solicitud[]>('/api/solicitudes' + query(f));
export const accionLab = (id: number, accion: AccionLab) =>
  api<Solicitud>(`/api/solicitudes/${id}/${accion}`, { method: 'POST' });
