import { useEffect, useState } from 'react';
import { api } from '../api';
import type { AuditPage, User } from '../types';
import { Err, Loading, Page } from '../ui';
import { fmtDate } from '../util';
import { useAuth } from '../auth';

export function AuditPageView() {
  const [data, setData] = useState<AuditPage|null>(null);
  const [verify, setVerify] = useState<any>(null);
  const [err,setErr]=useState('');
  const [entityType,setEntityType]=useState('');
  async function load(){ try{ const q = entityType?`?entityType=${encodeURIComponent(entityType)}`:''; setData(await api.get(`/api/audit${q}`)); } catch(e:any){ setErr(e.message);} }
  async function runVerify(){ try{ setVerify(await api.get('/api/audit/verify')); } catch(e:any){ setErr(e.message);} }
  useEffect(()=>{ load(); },[entityType]);
  if (err) return <Page title="Audit log"><Err msg={err}/></Page>;
  return <Page title="Audit log" subtitle="Immutable, hash-chained record of key actions." action={<button className="btn" onClick={runVerify}>Verify chain</button>}>
    {verify && <div className="notice" style={{marginBottom:14, background: verify.valid?'#eef6ea':'#fbeae8', color: verify.valid?'#345a3e':'#a23f32'}}>
      Chain {verify.valid?'valid':'INVALID'} — checked {verify.checkedRecords}/{verify.totalRecords} records.
    </div>}
    <div className="card panel">
      <div className="toolbar" style={{marginBottom:12}}>
        <label style={{margin:0}}>Entity type</label>
        <select style={{maxWidth:260}} value={entityType} onChange={e=>setEntityType(e.target.value)}>
          <option value="">All</option>
          {['SATELLITE_IMAGE','LAND_COVER_CHANGE','WILDLIFE_SPECIES','WILDLIFE_OBSERVATION','CAMERA_TRAP','FIRE_RISK_ASSESSMENT','RESTORATION_PROJECT','RESTORATION_ACTIVITY','FIELD_OPERATION','CONSERVATION_INCIDENT','USER','SYSTEM'].map(t=><option key={t}>{t}</option>)}
        </select>
      </div>
      {!data ? <Loading/> : <div className="scroll"><table><thead><tr><th>Time</th><th>Actor</th><th>Action</th><th>Entity</th><th>Summary</th><th>Hash</th></tr></thead><tbody>
        {data.items.map(a=><tr key={a.id}><td className="muted small">{fmtDate(a.occurredAt)}</td><td>{a.actorUsername}<div className="small muted">{a.actorRole}</div></td><td>{a.action}</td><td className="muted small">{a.entityType}{a.entityId?` / ${String(a.entityId||'').slice(0,8)}`:''}</td><td>{a.summary}</td><td className="small muted">{String(a.recordHash||'').slice(0,12)}…</td></tr>)}
        {data.items.length===0 && <tr><td colSpan={6} className="muted">No audit records.</td></tr>}
      </tbody></table></div>}
    </div>
  </Page>;
}

export function UsersPage() {
  const { role } = useAuth();
  const [items,setItems]=useState<User[]>([]);
  const [err,setErr]=useState(''); const [msg,setMsg]=useState('');
  const [form,setForm]=useState({username:'', password:'', displayName:'', email:'', role:'FIELD_WORKER', sensitiveLocationAccess:false});
  async function load(){ try{ setItems(await api.get('/api/users')); } catch(e:any){ setErr(e.message);} }
  useEffect(()=>{ load(); },[]);
  async function create(e:React.FormEvent){ e.preventDefault(); setErr(''); setMsg(''); try{ await api.post('/api/users', form); setMsg('User created.'); setForm({username:'',password:'',displayName:'',email:'',role:'FIELD_WORKER',sensitiveLocationAccess:false}); await load(); } catch(e:any){ setErr(e.message);} }
  async function toggle(u:User){ try{ await api.put(`/api/users/${u.id}`, {active: !u.active}); await load(); } catch(e:any){ setErr(e.message);} }
  if (!role('ADMIN')) return <Page title="Users"><Err msg="Admin role required."/></Page>;
  return <Page title="Users" subtitle="Manage platform accounts and roles.">
    {err && <Err msg={err}/>} {msg && <div className="notice" style={{marginBottom:14}}>{msg}</div>}
    <div className="grid two-even">
      <div className="card panel">
        <h3>Create user</h3>
        <form onSubmit={create}>
          <div className="form-grid">
            <div className="field"><label>Username</label><input value={form.username} onChange={e=>setForm({...form,username:e.target.value})} required/></div>
            <div className="field"><label>Display name</label><input value={form.displayName} onChange={e=>setForm({...form,displayName:e.target.value})} required/></div>
            <div className="field"><label>Email</label><input type="email" value={form.email} onChange={e=>setForm({...form,email:e.target.value})} required/></div>
            <div className="field"><label>Role</label><select value={form.role} onChange={e=>setForm({...form,role:e.target.value})}>{['ADMIN','CONSERVATION_OFFICER','RESEARCHER','FIELD_WORKER','AUDITOR'].map(r=><option key={r}>{r}</option>)}</select></div>
          </div>
          <div className="field"><label>Temporary password (min 12 chars)</label><input type="password" value={form.password} onChange={e=>setForm({...form,password:e.target.value})} required minLength={12}/></div>
          <label style={{display:'flex',gap:8,alignItems:'center',fontWeight:500}}><input type="checkbox" checked={form.sensitiveLocationAccess} onChange={e=>setForm({...form,sensitiveLocationAccess:e.target.checked})} style={{width:16}}/>Allow sensitive location access</label>
          <div className="form-actions"><button className="btn btn-primary">Create user</button></div>
        </form>
      </div>
      <div className="card panel">
        <h3>Existing users</h3>
        <div className="scroll"><table><thead><tr><th>User</th><th>Role</th><th>Active</th><th></th></tr></thead><tbody>
          {items.map(u=><tr key={u.id}><td>{u.displayName}<div className="small muted">{u.username} · {u.email}</div></td><td className="muted">{u.role}</td><td>{u.active?'Yes':'No'}</td><td><button className="btn btn-sm" onClick={()=>toggle(u)}>{u.active?'Disable':'Enable'}</button></td></tr>)}
        </tbody></table></div>
      </div>
    </div>
  </Page>;
}
