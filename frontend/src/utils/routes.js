const roleDashboardPaths = Object.freeze({
  PATIENT: '/patient/dashboard',
  DOCTOR: '/doctor/dashboard',
  ADMIN: '/admin/dashboard',
});

export function dashboardPathForRole(role) {
  return roleDashboardPaths[role] || '/login';
}
