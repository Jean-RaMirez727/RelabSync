import { useState } from 'react';
import { AuthProvider, useAuth } from './auth/AuthContext';
import Login from './components/Login';
import Catalogo from './components/Catalogo';
import Solicitudes from './components/Solicitudes';
import { mensajeDeError } from './api/cliente';

function Principal() {
  const { usuario, cargando, cerrarSesion } = useAuth();
  const [vista, setVista] = useState<'catalogo' | 'solicitudes'>('catalogo');
  const [refrescar, setRefrescar] = useState(0);
  const [errorSalida, setErrorSalida] = useState<string | null>(null);

  if (cargando) return <p className="centro">Cargando…</p>;
  if (!usuario) return <Login />;

  const esLab = usuario.rol === 'LABORATORISTA';
  return (
    <>
      <header className="encabezado">
        <strong>RelabSync</strong>
        <nav>
          <button className={vista === 'catalogo' ? 'activo' : 'secundario'} onClick={() => setVista('catalogo')}>Catálogo</button>
          <button className={vista === 'solicitudes' ? 'activo' : 'secundario'} onClick={() => setVista('solicitudes')}>
            {esLab ? 'Panel de solicitudes' : 'Mis solicitudes'}
          </button>
        </nav>
        <span className="usuario">{usuario.username} · {usuario.rol}</span>
        <button className="secundario" onClick={() => cerrarSesion().catch(e => setErrorSalida(mensajeDeError(e)))}>Cerrar sesión</button>
      </header>
      {errorSalida && <div className="alerta error">{errorSalida}</div>}
      <main className="contenido">
        {vista === 'catalogo'
          ? <Catalogo usuario={usuario} alCambiar={() => { setRefrescar(n => n + 1); setVista('solicitudes'); }} />
          : <Solicitudes usuario={usuario} refrescar={refrescar} />}
      </main>
    </>
  );
}

export default function App() {
  return <AuthProvider><Principal /></AuthProvider>;
}
