import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from './auth';

const nav = [
  { to:'/', label:'Dashboard', icon:'D' },
  { to:'/map', label:'Forest Map', icon:'M' },
  { to:'/satellite', label:'Satellite', icon:'S' },
  { to:'/biodiversity', label:'Biodiversity', icon:'B' },
  { to:'/fire', label:'Fire Risk', icon:'F' },
  { to:'/ecology', label:'Ecology', icon:'E' },
  { to:'/restoration', label:'Restoration', icon:'R' },
  { to:'/incidents', label:'Incidents', icon:'I' },
  { to:'/audit', label:'Audit', icon:'A', roles:['ADMIN','AUDITOR'] },
  { to:'/users', label:'Users', icon:'U', roles:['ADMIN'] },
];

export function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  return (
    <div className="app">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-mark">WG</div>
          <div>
            <div className="brand-name">WildForest</div>
            <div className="brand-sub">Guardian</div>
          </div>
        </div>
        <nav className="nav">
          {nav.filter(n => !n.roles || (user && n.roles.includes(user.role))).map(n => (
            <NavLink key={n.to} to={n.to} end={n.to==='/'} className={({isActive})=>'nav-link'+(isActive?' active':'')}>
              <span className="nav-icon">{n.icon}</span>{n.label}
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-foot">
          <div className="small muted">Signed in as</div>
          <div className="user-name">{user?.displayName}</div>
          <div className="role-pill">{user?.role.replaceAll('_',' ')}</div>
        </div>
      </aside>
      <div className="main">
        <header className="topbar">
          <div className="topbar-title">Forest intelligence & conservation operations</div>
          <div className="topbar-right">
            <span className="muted small">{user?.username}</span>
            <button className="btn btn-ghost" onClick={()=>{ logout(); navigate('/login'); }}>Sign out</button>
          </div>
        </header>
        <main className="content"><Outlet/></main>
      </div>
    </div>
  );
}

export function Page({title, subtitle, action, children}:{title:string; subtitle?:string; action?:React.ReactNode; children:React.ReactNode}) {
  return <div className="page">
    <div className="page-head">
      <div><h1>{title}</h1>{subtitle && <p className="muted">{subtitle}</p>}</div>
      {action && <div>{action}</div>}
    </div>
    {children}
  </div>;
}

export function Stat({label, value, tone, note}:{label:string; value:any; tone?:string; note?:string}) {
  return <div className={`card stat ${tone||''}`}><div className="stat-label">{label}</div><div className="stat-value">{value ?? '—'}</div>{note && <div className="stat-note">{note}</div>}</div>;
}

export function Badge({value}:{value:string}) {
  const v = (value||'').toUpperCase();
  const tone = /HIGH|EXTREME|CRITICAL|OPEN|ESCALATED|DECLINING|FAILED|REPORTED/.test(v) ? 'danger'
    : /MODERATE|PENDING|MONITORING|INVESTIGATING|TRIAGED|MEDIUM/.test(v) ? 'warn'
    : /ACTIVE|VERIFIED|RESOLVED|CLOSED|CONFIRMED|LOW|STABLE|INCREASING|COMPLETED|HEALTHY|ONLINE/.test(v) ? 'ok' : 'neutral';
  return <span className={`badge ${tone}`}>{value?.replaceAll('_',' ')}</span>;
}

export function Empty({text}:{text:string}){ return <div className="empty">{text}</div>; }
export function Loading(){ return <div className="loading">Loading…</div>; }
export function Err({msg}:{msg:string}){ return <div className="error-box">{msg}</div>; }
