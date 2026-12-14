export function formatDate(date, options = { month: 'short', day: 'numeric', year: 'numeric' }) {
  if (!date) return '—';
  return new Intl.DateTimeFormat('en', options).format(new Date(`${date}T12:00:00`));
}

export function formatTime(time) {
  if (!time) return '';
  const [hours, minutes] = time.split(':').map(Number);
  return new Intl.DateTimeFormat('en', { hour: 'numeric', minute: '2-digit' })
    .format(new Date(2000, 0, 1, hours, minutes));
}

export function fullName(person) {
  return [person?.firstName, person?.lastName].filter(Boolean).join(' ') || 'Hospital visitor';
}

export function localDateValue(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function localAppointmentStart(appointment) {
  return new Date(`${appointment.date}T${appointment.startTime}`);
}

export function canCancelAppointment(appointment, now = new Date()) {
  return ['PENDING', 'CONFIRMED'].includes(appointment.status)
    && localAppointmentStart(appointment).getTime() - now.getTime() >= 24 * 60 * 60 * 1000;
}

export function isUpcomingAppointment(appointment, now = new Date()) {
  return ['PENDING', 'CONFIRMED'].includes(appointment.status)
    && localAppointmentStart(appointment) >= now;
}
