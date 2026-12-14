import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { useAuth } from './context/AuthContext.jsx';
import { dashboardPathForRole } from './utils/routes.js';
import SiteLayout from './components/SiteLayout.jsx';
import DashboardLayout from './components/DashboardLayout.jsx';
import ProtectedRoute from './components/ProtectedRoute.jsx';
import HomePage from './pages/HomePage.jsx';
import AboutPage from './pages/AboutPage.jsx';
import DoctorsPage from './pages/DoctorsPage.jsx';
import DoctorProfilePage from './pages/DoctorProfilePage.jsx';
import { LoginPage, RegisterPage } from './pages/AuthPage.jsx';
import PatientDashboard from './pages/PatientDashboard.jsx';
import NotificationsPage from './pages/NotificationsPage.jsx';
import MedicalRecordsPage from './pages/MedicalRecordsPage.jsx';
import SymptomCheckerPage from './pages/SymptomCheckerPage.jsx';
import DoctorDashboard, { DoctorAvailabilityPage } from './pages/DoctorDashboard.jsx';
import {
  AdminAppointmentsPage,
  AdminDoctorsPage,
  AdminOverview,
  AdminPatientsPage,
  AdminSpecializationsPage,
} from './pages/AdminDashboard.jsx';

function RoleHome() {
  const { user } = useAuth();
  return <Navigate to={user ? dashboardPathForRole(user.role) : '/login'} replace />;
}

function NotFound() {
  const location = useLocation();
  return <main className="not-found"><span className="eyebrow">A little off course</span><h1>This page isn’t here.</h1><p>We couldn’t find <code>{location.pathname}</code>.</p><a className="btn btn-primary" href="/">Back to Northstar</a></main>;
}

export default function App() {
  return <Routes>
    <Route element={<SiteLayout />}>
      <Route index element={<HomePage />} />
      <Route path="about" element={<AboutPage />} />
      <Route path="doctors" element={<DoctorsPage />} />
      <Route path="doctors/:doctorId" element={<DoctorProfilePage />} />
      <Route path="login" element={<LoginPage />} />
      <Route path="register" element={<RegisterPage />} />
      <Route path="dashboard" element={<RoleHome />} />
      <Route path="*" element={<NotFound />} />
    </Route>
    <Route element={<ProtectedRoute allowedRole="PATIENT" />}>
      <Route element={<DashboardLayout allowedRole="PATIENT" />}>
        <Route path="patient" element={<Navigate to="/patient/dashboard" replace />} />
        <Route path="patient/dashboard" element={<PatientDashboard />} />
        <Route path="patient/notifications" element={<NotificationsPage />} />
        <Route path="patient/records" element={<MedicalRecordsPage />} />
        <Route path="patient/prescriptions" element={<MedicalRecordsPage prescriptionsOnly />} />
        <Route path="patient/symptom-checker" element={<SymptomCheckerPage />} />
      </Route>
    </Route>
    <Route element={<ProtectedRoute allowedRole="DOCTOR" />}>
      <Route element={<DashboardLayout allowedRole="DOCTOR" />}>
        <Route path="doctor" element={<Navigate to="/doctor/dashboard" replace />} />
        <Route path="doctor/dashboard" element={<DoctorDashboard />} />
        <Route path="doctor/notifications" element={<NotificationsPage />} />
        <Route path="doctor/availability" element={<DoctorAvailabilityPage />} />
      </Route>
    </Route>
    <Route element={<ProtectedRoute allowedRole="ADMIN" />}>
      <Route element={<DashboardLayout allowedRole="ADMIN" />}>
        <Route path="admin" element={<Navigate to="/admin/dashboard" replace />} />
        <Route path="admin/dashboard" element={<AdminOverview />} />
        <Route path="admin/notifications" element={<NotificationsPage />} />
        <Route path="admin/doctors" element={<AdminDoctorsPage />} />
        <Route path="admin/patients" element={<AdminPatientsPage />} />
        <Route path="admin/specializations" element={<AdminSpecializationsPage />} />
        <Route path="admin/appointments" element={<AdminAppointmentsPage />} />
      </Route>
    </Route>
    <Route path="*" element={<NotFound />} />
  </Routes>;
}
