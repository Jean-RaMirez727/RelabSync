import { useState, type FormEvent } from 'react';
import { useAuth } from '../auth/AuthContext';
import { mensajeDeError } from '../api/cliente';
import { Alerta } from './Comunes';

export default function Login() {
  const { iniciarSesion } = useAuth();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  async function enviar(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setEnviando(true);
    try {
      await iniciarSesion(username.trim(), password);
    } catch (err) {
      setError(mensajeDeError(err));
      setPassword('');
    } finally {
      setEnviando(false);
    }
  }

  return (
    <main className="login">
      <form className="tarjeta" onSubmit={enviar}>
        <h1>RelabSync</h1>
        <p className="sub">Préstamo y reserva de equipos de laboratorio</p>
        <Alerta mensaje={error} />
        <label>Usuario
          <input value={username} onChange={e => setUsername(e.target.value)} autoComplete="username" required autoFocus />
        </label>
        <label>Contraseña
          <input type="password" value={password} onChange={e => setPassword(e.target.value)} autoComplete="current-password" required />
        </label>
        <button type="submit" disabled={enviando}>{enviando ? 'Ingresando…' : 'Iniciar sesión'}</button>
        <p className="nota">Solo cuentas de demostración. No existe registro público.</p>
      </form>
    </main>
  );
}
