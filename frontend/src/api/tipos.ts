export type Rol = 'SOLICITANTE' | 'LABORATORISTA';
export interface Usuario { username: string; rol: Rol; }

export type EstadoUnidad = 'OPERATIVA' | 'FUERA_DE_SERVICIO';
export interface Unidad {
  id: number;
  codigo: string;
  nombre: string;
  categoria: string | null;
  estado: EstadoUnidad;
}
export interface UnidadForm { codigo: string; nombre: string; categoria: string; }

export type EstadoSolicitud =
  | 'PENDIENTE' | 'APROBADA' | 'RECHAZADA' | 'CANCELADA' | 'ENTREGADA' | 'DEVUELTA';
export interface Periodo { inicio: string; fin: string; }
export interface Solicitud {
  id: number;
  unidadId: number;
  solicitante: string;
  periodo: Periodo;
  estado: EstadoSolicitud;
  creadaEn: string;
  entregadaEn: string | null;
  devueltaEn: string | null;
}

export interface FiltrosSolicitud {
  estado?: EstadoSolicitud | '';
  unidadId?: number | '';
  solicitante?: string;
  desde?: string;
  hasta?: string;
}

export type AccionLab = 'aprobar' | 'rechazar' | 'entregar' | 'devolver';
