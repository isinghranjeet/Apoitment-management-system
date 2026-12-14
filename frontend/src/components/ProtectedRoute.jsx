import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';
import { dashboardPathForRole } from '../utils/routes.js';

export default function ProtectedRoute({ allowedRole }) {
  const { user } = useAuth();
  const location = useLocation();
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  if (allowedRole && user.role !== allowedRole) return <Navigate to={dashboardPathForRole(user.role)} replace />;
  return <Outlet />;
}
