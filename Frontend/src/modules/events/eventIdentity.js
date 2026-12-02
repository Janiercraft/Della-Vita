
export function eventTitle(event, enrollment = false) {
  const value = enrollment ? event?.nombreEvento : event?.nombre;
  return typeof value === 'string' && value.trim() ? value.trim() : 'Evento sin nombre';
}
