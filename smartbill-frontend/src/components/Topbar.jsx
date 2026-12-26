import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Menu, Search, Bell, ChevronDown, CalendarDays, LogOut, Building2, User, Settings, ArrowRight } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { getRoleMenu, roleLabels } from '../config/navigation';

const getInitials = (name) => {
  if (!name || !name.trim()) return 'U';
  return name.trim().split(/\s+/).slice(0, 2).map((part) => part[0].toUpperCase()).join('');
};

const Topbar = ({ setMobileOpen }) => {
  const navigate = useNavigate();
  const { user, role, selectedBusiness, logout } = useAuth();
  const [profileOpen, setProfileOpen] = useState(false);
  const [query, setQuery] = useState('');
  const [searchOpen, setSearchOpen] = useState(false);
  const profileRef = useRef(null);
  const searchRef = useRef(null);
  const inputRef = useRef(null);

  const searchableItems = [...getRoleMenu(role), ...(role === 'OWNER' ? [{ label: 'Settings', path: '/settings', icon: Settings }] : [])];
  const trimmedQuery = query.trim().toLowerCase();
  const matches = trimmedQuery
    ? searchableItems.filter((item) => item.label.toLowerCase().includes(trimmedQuery)).slice(0, 6)
    : searchableItems.slice(0, 6);

  useEffect(() => {
    const handleOutsideClick = (event) => {
      if (profileRef.current && !profileRef.current.contains(event.target)) setProfileOpen(false);
      if (searchRef.current && !searchRef.current.contains(event.target)) setSearchOpen(false);
    };
    const handleEscape = (event) => {
      if (event.key === 'Escape') { setProfileOpen(false); setSearchOpen(false); inputRef.current?.blur(); }
    };
    const handleShortcut = (event) => {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault();
        setSearchOpen(true);
        inputRef.current?.focus();
      }
    };
    document.addEventListener('mousedown', handleOutsideClick);
    document.addEventListener('keydown', handleEscape);
    document.addEventListener('keydown', handleShortcut);
    return () => {
      document.removeEventListener('mousedown', handleOutsideClick);
      document.removeEventListener('keydown', handleEscape);
      document.removeEventListener('keydown', handleShortcut);
    };
  }, []);

  const handleLogout = () => {
    setProfileOpen(false);
    logout();
    navigate('/login', { replace: true });
  };

  const handleSearchSubmit = (event) => {
    event.preventDefault();
    if (matches.length > 0) goTo(matches[0].path);
  };

  const goTo = (path) => {
    setQuery('');
    setSearchOpen(false);
    navigate(path);
  };

  const currentDate = new Date().toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });

  return (
    <header className="sb-topbar">
      <div className="sb-topbar-left">
        <button type="button" className="sb-icon-button sb-mobile-menu" onClick={() => setMobileOpen(true)} aria-label="Open navigation" aria-controls="smartbill-sidebar">
          <Menu size={21} />
        </button>

        <div className="sb-search-wrap" ref={searchRef}>
          <form className="sb-search" onSubmit={handleSearchSubmit} role="search">
            <Search size={18} />
            <input
              ref={inputRef}
              type="search"
              placeholder="Search pages..."
              aria-label="Search pages"
              value={query}
              onFocus={() => setSearchOpen(true)}
              onChange={(event) => { setQuery(event.target.value); setSearchOpen(true); }}
            />
            <span className="sb-search-shortcut">Ctrl K</span>
          </form>

          {searchOpen && (
            <div className="sb-search-results" role="listbox" aria-label="Search results">
              {matches.length === 0 ? (
                <div className="sb-search-empty">No matching pages found.</div>
              ) : (
                matches.map((item) => {
                  const Icon = item.icon;
                  return (
                    <button key={item.path} type="button" className="sb-search-result" role="option" onClick={() => goTo(item.path)}>
                      <Icon size={16} />
                      <span>{item.label}</span>
                      <ArrowRight size={14} />
                    </button>
                  );
                })
              )}
            </div>
          )}
        </div>
      </div>

      <div className="sb-topbar-right">
        <div className="sb-date-display">
          <CalendarDays size={17} />
          <span>{currentDate}</span>
        </div>

        <button
          type="button"
          className="sb-icon-button sb-notification"
          aria-label={role === 'SUPER_ADMIN' ? 'Platform audit logs' : 'Notifications'}
          title={role === 'SUPER_ADMIN' ? 'Platform audit logs' : 'Notifications'}
          onClick={() => navigate(role === 'SUPER_ADMIN' ? '/super-admin/audit-logs' : '/notifications')}
        >
          <Bell size={19} />
        </button>

        <div className="position-relative" ref={profileRef}>
          <button
            type="button"
            className="sb-topbar-profile border-0 bg-transparent"
            onClick={() => setProfileOpen((previous) => !previous)}
            aria-expanded={profileOpen}
            aria-haspopup="true"
            aria-label="User profile menu"
          >
            <div className="sb-avatar">{getInitials(user?.name)}</div>
            <div className="sb-profile-info">
              <strong>{user?.name || 'User'}</strong>
              <small>{roleLabels[role] || 'Business User'}</small>
            </div>
            <ChevronDown size={16} className={profileOpen ? 'rotate-180' : ''} />
          </button>

          {profileOpen && (
            <div className="dropdown-menu dropdown-menu-end show shadow-sm sb-profile-dropdown" role="menu">
              <div className="px-3 py-2">
                <div className="d-flex align-items-center gap-2 mb-2">
                  <User size={16} />
                  <strong>{user?.name || 'User'}</strong>
                </div>
                <small className="text-muted d-block text-break">{user?.email || 'No email available'}</small>
                <div className="d-flex align-items-start gap-2 mt-3">
                  <Building2 size={15} className="mt-1 flex-shrink-0" />
                  <small className="text-muted text-break">{role === 'SUPER_ADMIN' ? 'Platform Administration' : selectedBusiness?.businessName || 'Business'}</small>
                </div>
                <small className="text-muted d-block mt-2">{roleLabels[role] || 'Business User'}</small>
              </div>
              <div className="dropdown-divider" />
              <button type="button" className="dropdown-item text-danger d-flex align-items-center gap-2" onClick={handleLogout} role="menuitem">
                <LogOut size={16} />
                Logout
              </button>
            </div>
          )}
        </div>
      </div>
    </header>
  );
};

export default Topbar;
