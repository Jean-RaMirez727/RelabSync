import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import * as svc from '../api/servicios';
import { mensajeDeError } from '../api/cliente';
import type { Unidad, UnidadForm, Usuario } from '../api/tipos';
import { aBackend } from '../fechas';
import { Alerta, Insignia } from './Comunes';

interface Props { usuario: Usuario; alCambiar: () => void; }
const vacio: UnidadForm = { codigo: '', nombre: '', categoria: '' };

export default function Catalogo({ usuario, alCambiar }: Props) {
  const esLab = usuario.rol === 'LABORATORISTA';
  const [unidades, setUnidades] = useState<Unidad[]>([]);
  const [busqueda, setBusqueda] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [ok, setOk] = useState<string | null>(null);

  // Disponibilidad para un periodo
  const [inicio, setInicio] = useState('');
  const [fin, setFin] = useState('');
  const [disp, setDisp] = useState<Record<number, boolean>>({});

  // Reserva (solicitante)
  const [reservando, setReservando] = useState<Unidad | null>(null);

  // Formulario de unidad (laboratorista)
  const [form, setForm] = useState<UnidadForm>(vacio);
  const [editId, setEditId] = useState<number | null>(null);

  const cargar = useCallback(() => {
    svc.listarUnidades().then(setUnidades).catch(e => setError(mensajeDeError(e)));
  }, []);
  useEffect(cargar, [cargar]);

  const visibles = useMemo(() => {
    const q = busqueda.trim().toLowerCase();
    return unidades.filter(u => !q || [u.codigo, u.nombre, u.categoria ?? ''].some(t => t.toLowerCase().includes(q)));
  }, [unidades, busqueda]);

  async function consultarDisponibilidad() {
    setError(null);
    if (!inicio || !fin) { setError('Indique inicio y fin para consultar disponibilidad'); return; }
    try {
      const p = { inicio: aBackend(inicio), fin: aBackend(fin) };
      const res = await Promise.all(unidades.map(async u => [u.id, await svc.disponibilidad(u.id, p)] as const));
      setDisp(Object.fromEntries(res));
    } catch (e) { setError(mensajeDeError(e)); }
  }

  async function reservar(e: FormEvent) {
    e.preventDefault();
    if (!reservando) return;
    setError(null); setOk(null);
    try {
      await svc.crearSolicitud(reservando.id, { inicio: aBackend(inicio), fin: aBackend(fin) });
      setOk(`Solicitud creada para ${reservando.codigo}. Quedó PENDIENTE de aprobación.`);
      setReservando(null);
      alCambiar();
    } catch (err) { setError(mensajeDeError(err)); }
  }

  async function guardarUnidad(e: FormEvent) {
    e.preventDefault();
    setError(null); setOk(null);
    try {
      if (editId) await svc.actualizarUnidad(editId, form); else await svc.registrarUnidad(form);
      setOk(editId ? 'Unidad actualizada' : 'Unidad registrada');
      setForm(vacio); setEditId(null); cargar();
    } catch (err) { setError(mensajeDeError(err)); }
  }

  async function cambiarEstado(u: Unidad) {
    setError(null); setOk(null);
    try {
      await svc.cambiarEstadoUnidad(u.id, u.estado === 'OPERATIVA' ? 'FUERA_DE_SERVICIO' : 'OPERATIVA');
      cargar();
    } catch (err) { setError(mensajeDeError(err)); }
  }

  return (
    <section>
      <h2>Catálogo de unidades</h2>
      <Alerta mensaje={error} alCerrar={() => setError(null)} />
      <Alerta mensaje={ok} tipo="ok" alCerrar={() => setOk(null)} />

      <div className="barra">
        <input placeholder="Buscar por código, nombre o categoría" value={busqueda} onChange={e => setBusqueda(e.target.value)} />
        <label>Inicio <input type="datetime-local" value={inicio} onChange={e => setInicio(e.target.value)} /></label>
        <label>Fin <input type="datetime-local" value={fin} onChange={e => setFin(e.target.value)} /></label>
        <button className="secundario" onClick={consultarDisponibilidad}>Ver disponibilidad</button>
      </div>

      {esLab && (
        <form className="barra tarjeta" onSubmit={guardarUnidad}>
          <strong>{editId ? 'Editar unidad' : 'Nueva unidad'}</strong>
          <input placeholder="Código (p. ej. LAP-010)" value={form.codigo} onChange={e => setForm({ ...form, codigo: e.target.value })} required />
          <input placeholder="Nombre" value={form.nombre} onChange={e => setForm({ ...form, nombre: e.target.value })} required />
          <input placeholder="Categoría" value={form.categoria} onChange={e => setForm({ ...form, categoria: e.target.value })} />
          <button type="submit">{editId ? 'Guardar cambios' : 'Registrar'}</button>
          {editId && <button type="button" className="secundario" onClick={() => { setEditId(null); setForm(vacio); }}>Cancelar</button>}
        </form>
      )}

      {reservando && (
        <form className="barra tarjeta" onSubmit={reservar}>
          <strong>Reservar {reservando.codigo} — {reservando.nombre}</strong>
          <label>Inicio <input type="datetime-local" value={inicio} onChange={e => setInicio(e.target.value)} required /></label>
          <label>Fin <input type="datetime-local" value={fin} onChange={e => setFin(e.target.value)} required /></label>
          <button type="submit">Enviar solicitud</button>
          <button type="button" className="secundario" onClick={() => setReservando(null)}>Cancelar</button>
        </form>
      )}

      <div className="tabla-wrap">
        <table>
          <thead><tr><th>Código</th><th>Nombre</th><th>Categoría</th><th>Estado</th><th>Disponible en el periodo</th><th>Acciones</th></tr></thead>
          <tbody>
            {visibles.map(u => (
              <tr key={u.id}>
                <td>{u.codigo}</td><td>{u.nombre}</td><td>{u.categoria ?? '—'}</td>
                <td><Insignia estado={u.estado} /></td>
                <td>{disp[u.id] === undefined ? '—' : disp[u.id] ? '✔ Sí' : '✘ No'}</td>
                <td className="acciones">
                  {!esLab && <button disabled={u.estado !== 'OPERATIVA'} onClick={() => { setReservando(u); setOk(null); }}>Reservar</button>}
                  {esLab && <>
                    <button className="secundario" onClick={() => { setEditId(u.id); setForm({ codigo: u.codigo, nombre: u.nombre, categoria: u.categoria ?? '' }); }}>Editar</button>
                    <button className="secundario" onClick={() => cambiarEstado(u)}>{u.estado === 'OPERATIVA' ? 'Poner fuera de servicio' : 'Poner operativa'}</button>
                  </>}
                </td>
              </tr>
            ))}
            {visibles.length === 0 && <tr><td colSpan={6} className="vacio">Sin resultados</td></tr>}
          </tbody>
        </table>
      </div>
    </section>
  );
}
