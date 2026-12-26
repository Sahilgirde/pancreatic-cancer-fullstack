import { Activity, FileSearch, History, LayoutDashboard, LogOut, Microscope, Users } from 'lucide-react';
import { NavLink, Outlet } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function Layout() {
  const { user, logout } = useAuth();

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="sidebar-brand">
          <div className="sidebar-brand-icon">
            <Microscope size={22} />
          </div>
          <div>
            <div style={{ fontWeight: 700, fontSize: '1rem', color: '#fff' }}>PancreaAI</div>
            <div style={{ fontSize: '0.75rem', color: '#94a3b8' }}>Quantum-CNN Clinical</div>
          </div>
        </div>

        <nav className="sidebar-nav">
          <NavLink to="/" end className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            <LayoutDashboard size={18} />
            Dashboard
          </NavLink>
          <NavLink to="/analyze" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            <Activity size={18} />
            Analyze CT Scan
          </NavLink>
          <NavLink to="/history" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            <History size={18} />
            Scan History
          </NavLink>
          <NavLink to="/patients" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            <Users size={18} />
            Patients
          </NavLink>
          <a
            href="/swagger-ui.html"
            target="_blank"
            rel="noreferrer"
            className="nav-link"
          >
            <FileSearch size={18} />
            API Docs (Swagger)
          </a>
        </nav>

        <div style={{ borderTop: '1px solid rgba(255,255,255,0.1)', paddingTop: '1rem' }}>
          <div style={{ fontSize: '0.85rem', fontWeight: 600, color: '#fff' }}>
            {user?.fullName}
          </div>
          <div style={{ fontSize: '0.75rem', color: '#94a3b8', marginBottom: '0.75rem' }}>
            {user?.role} · {user?.specialization}
          </div>
          <button
            onClick={logout}
            className="btn"
            style={{
              width: '100%',
              background: 'rgba(255,255,255,0.08)',
              color: '#e2e8f0',
            }}
          >
            <LogOut size={16} />
            Sign Out
          </button>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div style={{ fontWeight: 600, color: '#334155' }}>
            Pancreatic Cancer Detection & Clinical Management System
          </div>
          <div style={{ fontSize: '0.85rem', color: '#64748b' }}>
            Java 21 · Spring Boot · React · MySQL · PyTorch + PennyLane
          </div>
        </header>
        <main className="page-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}

