import { NavLink } from 'react-router-dom';
import { Store, ChevronLeft, ChevronRight, X, Settings } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { menuByRole, roleLabels } from '../config/navigation';

const getInitials = (name) => {
  if (!name || !name.trim()) return 'U';
  return name.trim().split(/\s+/).slice(0, 2).map((part) => part[0].toUpperCase()).join('');
};

const Sidebar = ({ collapsed, setCollapsed, mobileOpen, setMobileOpen }) => {
  const { user, role, selectedBusiness } = useAuth();
  const menuItems = menuByRole[role] || [];
  const closeMobileSidebar = () => setMobileOpen(false);

  return (
    <>
      {mobileOpen && <div className="sb-mobile-overlay" onClick={closeMobileSidebar} aria-hidden="true" />}

      <aside
        id="smartbill-sidebar"
        className={`sb-sidebar ${collapsed ? 'sb-sidebar-collapsed' : ''} ${mobileOpen ? 'sb-sidebar-mobile-open' : ''}`}
        aria-label="Main navigation"
      >
        <div className="sb-brand">
          <div className="sb-brand-icon"><Store size={23} /></div>
          <div className="sb-brand-text">
            <h5>SmartBill <span>360</span></h5>
            <small>{role === 'SUPER_ADMIN' ? 'PLATFORM MANAGEMENT' : 'BUSINESS MANAGEMENT'}</small>
          </div>
          <button type="button" className="sb-mobile-close" onClick={closeMobileSidebar} aria-label="Close navigation">
            <X size={20} />
          </button>
        </div>

        <div className="sb-menu-label">{role === 'SUPER_ADMIN' ? 'PLATFORM' : 'WORKSPACE'}</div>

        <nav className="sb-navigation">
          {menuItems.map((item, index) => {
            const Icon = item.icon;
            const isSettings = item.path === '/settings';
            return (
              <NavLink
                key={item.path}
                to={item.path}
                end={item.path === '/dashboard' || item.path === '/super-admin'}
                title={collapsed ? item.label : undefined}
                className={({ isActive }) => `sb-nav-link ${isSettings ? 'sb-nav-settings' : `sb-nav-color-${index % 6}`} ${isActive ? 'active' : ''}`}
                onClick={closeMobileSidebar}
              >
                <Icon size={19} strokeWidth={1.9} />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="sb-sidebar-bottom">
          {role === 'OWNER' && (
            <div className="sb-sidebar-settings">
              <div className="sb-menu-label">PREFERENCES</div>
              <NavLink to="/settings" title={collapsed ? 'Settings' : undefined} className={({ isActive }) => `sb-nav-link sb-nav-settings ${isActive ? 'active' : ''}`} onClick={closeMobileSidebar}>
                <Settings size={19} />
                <span>Settings</span>
              </NavLink>
            </div>
          )}

          <div className="sb-sidebar-user">
            <div className="sb-avatar">{getInitials(user?.name)}</div>
            <div className="sb-user-details">
              <strong>{user?.name || 'User'}</strong>
              <small>{roleLabels[role] || 'Business User'}</small>
              {role !== 'SUPER_ADMIN' && selectedBusiness?.businessName && (
                <small title={selectedBusiness.businessName}>{selectedBusiness.businessName}</small>
              )}
            </div>
          </div>
        </div>

        <button
          type="button"
          className="sb-collapse-button"
          onClick={() => setCollapsed((previous) => !previous)}
          aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
          aria-expanded={!collapsed}
        >
          {collapsed ? <ChevronRight size={17} /> : <ChevronLeft size={17} />}
        </button>
      </aside>
    </>
  );
};

export default Sidebar;
