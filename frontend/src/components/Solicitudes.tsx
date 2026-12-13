import { useCallback, useEffect, useState } from 'react';
import * as svc from '../api/servicios';
import { mensajeDeError } from '../api/cliente';
import type { AccionLab, EstadoSolicitud, FiltrosSolicitud, Solicitud, Unidad, Usuario } from '../api/tipos';
import { aBackend, formatear } from '../fechas';
import { Alerta, Insignia } from './Comunes';

const ESTADOS: EstadoSolicitud[] = ['PENDIENTE', 'APROBADA', 'RECHAZADA', 'CANCELADA', 'ENTREGADA', 'DEVUELTA'];

/** Botones por estado y perfil (solo comodidad: el backend valida todo igualmente). */
const ACCIONES_LAB: Partial<Record<EstadoSolicitud, { accion: AccionLab; texto: string }[]>> = {
  PENDIENTE: [{ accion: 'aprobar', texto: 'Aprobar' }, { accion: 'rechazar', texto: 'Rechazar' }],
  APROBADA: [{ accion: 'entregar', texto: 'Entregar' }],
  ENTREGADA: [{ accion: 'devolver', texto: 'Devolver' }],
};

interface Props { usuario: Usuario; refrescar: number; }

export default function Solicitudes({ usuario, refrescar }: Props) {
  const esLab = usuario.rol === 'LABORATORISTA';
  const [datos, setDatos] = useState<Solicitud[]>([]);
  const [unidades, setUnidades] = useState<Unidad[]>([]);
  const [filtros, setFiltros] = useState<FiltrosSolicitud>({ estado: '', unidadId: '', solicitante: '', desde: '', hasta: '' });
  const [error, setError] = useState<string | null>(null);
  const [ok, setOk] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState<number | null>(null);

  const buscar = useCallback(async (f: FiltrosSolicitud) => {
    setError(null);
    const limpio: FiltrosSolicitud = {
      ...f,
      desde: f.desde ? aBackend(f.desde) : '',
      hasta: f.hasta ? aBackend(f.hasta) : '',
      // El solicitante no puede filtrar por otra persona; el backend igualmente lo ignora.
      solicitante: esLab ? f.solicitante : '',
    };
    try { setDatos(await (esLab ? svc.listarTodas(limpio) : svc.listarMias(limpio))); }
    catch (e) { setError(mensajeDeError(e)); }
  }, [esLab]);

  useEffect(() => { svc.listarUnidades().then(setUnidades).catch(() => undefined); }, []);
  // eslint-disable-next-line react-hooks/exhaustive-deps
  useEffect(() => { buscar(filtros); }, [refrescar, buscar]);

  const nombreUnidad = (id: number) => unidades.find(u => u.id === id)?.codigo ?? `#${id}`;

  async function ejecutar(s: Solicitud, fn: () => Promise<Solicitud>, msg: string) {
    setError(null); setOk(null); setOcupado(s.id);
    try { await fn(); setOk(`Solicitud #${s.id}: ${msg}`); await buscar(filtros); }
        catch (e) { await buscar(filtros); setError(mensajeDeError(e)); }
    finally { setOcupado(null); }
  }

  const set = <K extends keyof FiltrosSolicitud>(k: K, v: FiltrosSolicitud[K]) => setFiltros(f => ({ ...f, [k]: v }));

  return (
    <section>
      <h2>{esLab ? 'Panel del laboratorista · Solicitudes' : 'Mis solicitudes'}</h2>
      <Alerta mensaje={error} alCerrar={() => setError(null)} />
      <Alerta mensaje={ok} tipo="ok" alCerrar={() => setOk(null)} />

      <form className="barra" onSubmit={e => { e.preventDefault(); buscar(filtros); }}>
        <label>Estado
          <select value={filtros.estado ?? ''} onChange={e => set('estado', e.target.value as EstadoSolicitud | '')}>
            <option value="">Todos</option>{ESTADOS.map(s => <option key={s}>{s}</option>)}
          </select>
        </label>
        <label>Unidad
          <select value={filtros.unidadId ?? ''} onChange={e => set('unidadId', e.target.value ? Number(e.target.value) : '')}>
            <option value="">Todas</option>{unidades.map(u => <option key={u.id} value={u.id}>{u.codigo}</option>)}
          </select>
        </label>
        {esLab && <label>Solicitante
          <input placeholder="texto parcial" value={filtros.solicitante ?? ''} onChange={e => set('solicitante', e.target.value)} />
        </label>}
        <label>Desde <input type="datetime-local" value={filtros.desde ?? ''} onChange={e => set('desde', e.target.value)} /></label>
        <label>Hasta <input type="datetime-local" value={filtros.hasta ?? ''} onChange={e => set('hasta', e.target.value)} /></label>
        <button type="submit">Buscar</button>
        <button type="button" className="secundario" onClick={() => {
          const v: FiltrosSolicitud = { estado: '', unidadId: '', solicitante: '', desde: '', hasta: '' };
          setFiltros(v); buscar(v);
        }}>Limpiar</button>
      </form>

      <div className="tabla-wrap">
        <table>
          <thead><tr>
            <th>#</th><th>Unidad</th>{esLab && <th>Solicitante</th>}
            <th>Periodo</th><th>Estado</th><th>Entregada</th><th>Devuelta</th><th>Acciones</th>
          </tr></thead>
          <tbody>
            {datos.map(s => (
              <tr key={s.id}>
                <td>{s.id}</td><td>{nombreUnidad(s.unidadId)}</td>{esLab && <td>{s.solicitante}</td>}
                <td>{formatear(s.periodo.inicio)} → {formatear(s.periodo.fin)}</td>
                <td><Insignia estado={s.estado} /></td>
                <td>{formatear(s.entregadaEn)}</td><td>{formatear(s.devueltaEn)}</td>
                <td className="acciones">
                  {!esLab && (s.estado === 'PENDIENTE' || s.estado === 'APROBADA') && (
                    <button className="peligro" disabled={ocupado === s.id}
                      onClick={() => ejecutar(s, () => svc.cancelarPropia(s.id), 'cancelada')}>Cancelar</button>
                  )}
                  {esLab && ACCIONES_LAB[s.estado]?.map(a => (
                    <button key={a.accion} className={a.accion === 'rechazar' ? 'peligro' : ''} disabled={ocupado === s.id}
                      onClick={() => ejecutar(s, () => svc.accionLab(s.id, a.accion), `${a.texto.toLowerCase()} correctamente`)}>{a.texto}</button>
                  ))}
                </td>
              </tr>
            ))}
            {datos.length === 0 && <tr><td colSpan={esLab ? 8 : 7} className="vacio">Sin solicitudes</td></tr>}
          </tbody>
        </table>
      </div>
    </section>
  );
}
