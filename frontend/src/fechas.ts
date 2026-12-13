/** El backend usa ISO sin zona: yyyy-MM-ddTHH:mm:ss. <input type="datetime-local"> da yyyy-MM-ddTHH:mm. */
export const aBackend = (v: string): string => (v.length === 16 ? `${v}:00` : v);

export function formatear(iso: string | null): string {
  if (!iso) return '—';
  const d = new Date(iso);
  return isNaN(d.getTime()) ? iso : d.toLocaleString('es-EC', { dateStyle: 'short', timeStyle: 'short' });
}
