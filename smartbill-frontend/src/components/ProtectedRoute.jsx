import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function ProtectedRoute({ requireBusiness = true }) {
  const { isAuthenticated, hasSelectedBusiness, role } = useAuth();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  if (requireBusiness && role === 'SUPER_ADMIN') {
    return <Navigate to="/super-admin" replace />;
  }

  if (requireBusiness && !hasSelectedBusiness) {
    return <Navigate to="/select-business" replace />;
  }

  return <Outlet />;
}
