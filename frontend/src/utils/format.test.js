import { describe, expect, it } from 'vitest';
import { canCancelAppointment, formatDate, formatTime, isUpcomingAppointment, localDateValue } from './format.js';

describe('appointment formatting and eligibility', () => {
  it('formats the dates and times returned by the Spring API', () => {
    expect(formatDate('2026-03-19')).toBe('Mar 19, 2026');
    expect(formatTime('13:30:00')).toBe('1:30 PM');
  });

  it('allows cancellation only at least 24 hours before an active appointment', () => {
    const now = new Date(2026, 2, 1, 10, 0);
    expect(canCancelAppointment({ date: '2026-03-02', startTime: '10:00:00', status: 'PENDING' }, now)).toBe(true);
    expect(canCancelAppointment({ date: '2026-03-02', startTime: '09:59:00', status: 'CONFIRMED' }, now)).toBe(false);
    expect(canCancelAppointment({ date: '2026-03-05', startTime: '10:00:00', status: 'CANCELLED' }, now)).toBe(false);
  });

  it('separates future active visits from appointment history', () => {
    const future = { date: '2026-03-05', startTime: '10:00:00', status: 'CONFIRMED' };
    const cancelled = { ...future, status: 'CANCELLED' };
    const now = new Date(2026, 2, 1);
    expect(isUpcomingAppointment(future, now)).toBe(true);
    expect(isUpcomingAppointment(cancelled, now)).toBe(false);
  });

  it('uses the local calendar date for date inputs', () => {
    expect(localDateValue(new Date(2026, 10, 2, 0, 15))).toBe('2026-11-02');
  });
});
