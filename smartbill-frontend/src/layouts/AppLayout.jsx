import { useState } from 'react';
import { Outlet } from 'react-router-dom';
import { motion } from 'framer-motion';

import Sidebar from '../components/Sidebar';
import Topbar from '../components/Topbar';
import '../styles/layout.css';

function AppLayout() {
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);

  return (
    <div className="sb-app">
      <Sidebar
        collapsed={collapsed}
        setCollapsed={setCollapsed}
        mobileOpen={mobileOpen}
        setMobileOpen={setMobileOpen}
      />

      <motion.div
        className={`sb-main ${collapsed ? 'sb-main-expanded' : ''}`}
        initial={{ opacity: 0 }}
        animate={{ opacity: 1 }}
        transition={{ duration: 0.25 }}
      >
        <Topbar setMobileOpen={setMobileOpen} />

        <main className="sb-content">
          <Outlet />
        </main>
      </motion.div>
    </div>
  );
}

export default AppLayout;