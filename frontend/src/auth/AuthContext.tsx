import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { EVENTO_SESION_EXPIRADA } from '../api/cliente';
import * as svc from '../api/servicios';
import type { Usuario } from '../api/tipos';

interface AuthCtx {
  usuario: Usuario | null;
  cargando: boolean;
  iniciarSesion: (u: string, p: string) => Promise<void>;
  cerrarSesion: () => Promise<void>;
}
const Ctx = createContext<AuthCtx | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [usuario, setUsuario] = useState<Usuario | null>(null);
  const [cargando, setCargando] = useState(true);

  // Al cargar: ¿hay sesión en el servidor? (401 → mostrar login). El usuario vive solo en memoria.
  useEffect(() => {
    svc.usuarioActual().then(setUsuario).catch(() => setUsuario(null)).finally(() => setCargando(false));
  }, []);

  useEffect(() => {
    const alExpirar = () => setUsuario(null);
    window.addEventListener(EVENTO_SESION_EXPIRADA, alExpirar);
    return () => window.removeEventListener(EVENTO_SESION_EXPIRADA, alExpirar);
  }, []);

  const iniciarSesion = useCallback(async (u: string, p: string) => {
    setUsuario(await svc.login(u, p));
  }, []);

  const cerrarSesion = useCallback(async () => {
    try { await svc.logout(); } finally { setUsuario(null); }
  }, []);

  return <Ctx.Provider value={{ usuario, cargando, iniciarSesion, cerrarSesion }}>{children}</Ctx.Provider>;
}

export function useAuth(): AuthCtx {
  const c = useContext(Ctx);
  if (!c) throw new Error('useAuth fuera de AuthProvider');
  return c;
}
