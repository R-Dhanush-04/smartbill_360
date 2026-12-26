import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { ShieldAlert, ArrowRight } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function UnauthorizedPage() {
  const { role } = useAuth();
  const home = role === 'SUPER_ADMIN' ? '/super-admin' : '/dashboard';

  return (
    <div className="sb-unauthorized-page">
      <motion.div className="sb-unauthorized-card sb-card" initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.35 }}>
        <div className="sb-unauthorized-icon"><ShieldAlert size={34} /></div>
        <span className="sb-eyebrow">ACCESS RESTRICTED</span>
        <h1>Access denied</h1>
        <p>Your current role does not include permission for this workspace. Contact your administrator if you believe this is incorrect.</p>
        <Link to={home} className="sb-primary-button">Back to dashboard <ArrowRight size={16} /></Link>
      </motion.div>
    </div>
  );
}
