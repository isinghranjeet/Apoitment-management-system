import { describe, expect, it } from 'vitest';
import { dashboardPathForRole } from './routes.js';

describe('role dashboard routing', () => {
  it.each([
    ['PATIENT', '/patient/dashboard'],
    ['DOCTOR', '/doctor/dashboard'],
    ['ADMIN', '/admin/dashboard'],
  ])('routes %s to its dashboard', (role, expectedPath) => {
    expect(dashboardPathForRole(role)).toBe(expectedPath);
  });

  it('does not route unknown roles to a privileged dashboard', () => {
    expect(dashboardPathForRole('UNKNOWN')).toBe('/login');
  });
});
