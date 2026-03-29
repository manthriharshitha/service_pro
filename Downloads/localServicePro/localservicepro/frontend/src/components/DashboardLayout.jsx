import { useMemo, useState } from 'react';
import AssistantChatWidget from './AssistantChatWidget';

const NAV_ICONS = {
  dashboard: '◈',
  services: '⬡',
  bookings: '◷',
  earnings: '◎',
  reviews: '✦',
  profile: '◉',
  users: '◈',
  analytics: '▣',
  monitoring: '◉',
  logout: '⎋',
};

export default function DashboardLayout({ title, welcomeName, sections, onLogout, children }) {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);

  const menuItems = useMemo(() => [
    ...sections,
    { key: 'logout', label: 'Logout', action: onLogout },
  ], [sections, onLogout]);

  const scrollToSection = (sectionId) => {
    const target = document.getElementById(sectionId);
    if (target) {
      target.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
    setSidebarOpen(false);
  };

  const initials = (welcomeName || 'U')
    .split(' ')
    .map((w) => w.charAt(0))
    .slice(0, 2)
    .join('')
    .toUpperCase();

  return (
    <div className="dashboard-shell">
      {/* Sidebar */}
      <aside className={`dashboard-sidebar ${sidebarOpen ? 'open' : ''}`}>
        <div className="sidebar-brand">
          <div className="brand-icon">⚡</div>
          <div>
            <div className="brand-text">ServicePro</div>
            <div className="brand-sub">Management Platform</div>
          </div>
        </div>

        <nav className="sidebar-nav">
          {menuItems.map((item) => (
            <button
              key={item.key}
              type="button"
              className={`sidebar-link ${item.key === 'logout' ? 'danger' : ''}`}
              onClick={() => {
                if (item.action) { item.action(); return; }
                scrollToSection(item.key);
              }}
            >
              <span>{NAV_ICONS[item.key] || '•'}</span>
              <span>{item.label}</span>
            </button>
          ))}
        </nav>
      </aside>

      {sidebarOpen && (
        <button
          type="button"
          className="sidebar-backdrop"
          onClick={() => setSidebarOpen(false)}
          aria-label="Close menu"
        />
      )}

      {/* Main area */}
      <div className="dashboard-main-area">
        {/* Top navbar */}
        <header className="dashboard-topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="menu-btn"
              onClick={() => setSidebarOpen((prev) => !prev)}
              aria-label="Toggle sidebar"
            >
              ☰
            </button>
            <div>
              <h1>{title}</h1>
              <p className="muted-text">Welcome back, {welcomeName || 'User'}</p>
            </div>
          </div>

          <div className="topbar-right">
            <div className="topbar-badge">
              <span>●</span> Live
            </div>

            <div className="profile-menu-wrap">
              <button
                type="button"
                className="profile-btn"
                onClick={() => setProfileOpen((prev) => !prev)}
              >
                <div className="profile-avatar">{initials}</div>
                <span className="profile-name">{welcomeName || 'User'}</span>
                <span className="profile-chevron">▾</span>
              </button>

              {profileOpen && (
                <div className="profile-dropdown">
                  <div className="profile-dropdown-header">
                    <div className="profile-dropdown-name">{welcomeName || 'User'}</div>
                    <div className="profile-dropdown-role">{title}</div>
                  </div>
                  <button
                    type="button"
                    onClick={() => { scrollToSection('profile'); setProfileOpen(false); }}
                  >
                    ◉ View Profile
                  </button>
                  <button
                    type="button"
                    className="danger"
                    onClick={onLogout}
                  >
                    ⎋ Logout
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="dashboard-content fade-in">{children}</main>
        <AssistantChatWidget />
      </div>
    </div>
  );
}
