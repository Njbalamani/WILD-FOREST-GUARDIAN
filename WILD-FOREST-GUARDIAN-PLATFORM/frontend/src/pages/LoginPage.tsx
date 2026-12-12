import { Navigate } from 'react-router-dom';
import { useState } from 'react';
import { useAuth } from '../auth';

export function LoginPage() {
  const { login, user } = useAuth();
  const [username, setUsername] = useState('admin');
  const [password, setPassword] = useState('Admin#12345');
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);
  if (user) return <Navigate to="/" replace />;
  async function submit(e: React.FormEvent) {
    e.preventDefault(); setErr(''); setBusy(true);
    try { await login(username, password); }
    catch (ex:any) { setErr(ex.message || 'Login failed'); }
    finally { setBusy(false); }
  }
  function fill(u:string,p:string){ setUsername(u); setPassword(p); }
  return <div className="login-wrap">
    <div className="login-hero">
      <div>
        <div className="login-kicker">Conservation intelligence platform</div>
        <h1>See the forest clearly. Act before loss becomes permanent.</h1>
        <p>WildForest Guardian brings satellite signals, biodiversity records, fire-risk estimates, and field operations into one trusted workspace for conservation teams.</p>
        <div className="login-points">
          <div className="login-point"><b>Honest analytics.</b> Change detection and risk scores are transparent estimates, never presented as real-time emergency detection.</div>
          <div className="login-point"><b>Field-ready records.</b> Observations, incidents, restoration work, and evidence stay linked to place and time.</div>
          <div className="login-point"><b>Role-aware access.</b> Sensitive locations and admin actions are protected by server-side roles.</div>
        </div>
      </div>
      <div className="small" style={{color:'#b7d6c2'}}>Demo workspace. Synthetic/illustrative data where noted.</div>
    </div>
    <div className="login-panel">
      <form className="login-card" onSubmit={submit}>
        <h2>Sign in</h2>
        <p className="muted">Use a demo account to explore the platform.</p>
        {err && <div className="error-box">{err}</div>}
        <div className="field"><label>Username</label><input value={username} onChange={e=>setUsername(e.target.value)} autoComplete="username" /></div>
        <div className="field"><label>Password</label><input type="password" value={password} onChange={e=>setPassword(e.target.value)} autoComplete="current-password" /></div>
        <button className="btn btn-primary" style={{width:'100%'}} disabled={busy}>{busy?'Signing in…':'Sign in'}</button>
        <div className="demo-box">
          <div><b>Demo accounts</b> (click to fill)</div>
          <div><a href="#" onClick={(e)=>{e.preventDefault();fill('admin','Admin#12345')}}>admin / Admin#12345</a> — full access</div>
          <div><a href="#" onClick={(e)=>{e.preventDefault();fill('officer','Officer#12345')}}>officer / Officer#12345</a> — conservation operations</div>
          <div><a href="#" onClick={(e)=>{e.preventDefault();fill('researcher','Researcher#12345')}}>researcher / Researcher#12345</a> — analysis & review</div>
          <div><a href="#" onClick={(e)=>{e.preventDefault();fill('field','Field#12345')}}>field / Field#12345</a> — field capture</div>
          <div><a href="#" onClick={(e)=>{e.preventDefault();fill('auditor','Auditor#12345')}}>auditor / Auditor#12345</a> — read + audit</div>
        </div>
      </form>
    </div>
  </div>;
}
