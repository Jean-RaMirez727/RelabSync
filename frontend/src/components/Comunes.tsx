import type { EstadoSolicitud, EstadoUnidad } from '../api/tipos';

export function Insignia({ estado }: { estado: EstadoSolicitud | EstadoUnidad }) {
  return <span className={`insignia ${estado.toLowerCase()}`}>{estado.replace(/_/g, ' ')}</span>;
}

export function Alerta({ mensaje, tipo = 'error', alCerrar }: {
  mensaje: string | null; tipo?: 'error' | 'ok'; alCerrar?: () => void;
}) {
  if (!mensaje) return null;
  return (
    <div className={`alerta ${tipo}`} role={tipo === 'error' ? 'alert' : 'status'}>
      <span>{mensaje}</span>
      {alCerrar && <button className="enlace" onClick={alCerrar} aria-label="Cerrar">×</button>}
    </div>
  );
}
