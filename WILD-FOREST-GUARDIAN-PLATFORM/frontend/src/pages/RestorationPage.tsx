import { useEffect, useState } from 'react';
import { api } from '../api';
import type { Activity, FieldOp, Project, Zone, Forest } from '../types';
import { Badge, Err, Page } from '../ui';
import { fmtDate, num } from '../util';
import { useAuth } from '../auth';

export function RestorationPage() {
  const { role } = useAuth();
  const canWrite = role('ADMIN','CONSERVATION_OFFICER','RESEARCHER','FIELD_WORKER');
  const [projects, setProjects] = useState<Project[]>([]);
  const [ops, setOps] = useState<FieldOp[]>([]);
  const [forests, setForests] = useState<Forest[]>([]);
  const [zones, setZones] = useState<Zone[]>([]);
  const [selected, setSelected] = useState<Project|null>(null);
  const [activities, setActivities] = useState<Activity[]>([]);
  const [err,setErr]=useState(''); const [msg,setMsg]=useState(''); const [busy,setBusy]=useState(false);
  const [pForm,setPForm]=useState({name:'', forestRegionId:'', zoneId:'', startDate:'', targetAreaHa:'10', speciesPlanted:'', leadName:'', targetSurvivalRate:'75', description:''});
  const [aForm,setAForm]=useState({activityType:'PLANTING', performedAt:'', team:'', seedlingsPlanted:'', survivalCount:'', notes:'', areaPlantedHa:''});
  const [opForm,setOpForm]=useState({code:'', title:'', operationType:'PATROL', scheduledDate:'', status:'PLANNED', assignedTeam:'', teamSize:'', leadName:'', zoneId:'', notes:''});

  async function load(){ try{ const [p,o,f,z]=await Promise.all([api.get('/api/restoration/projects'), api.get('/api/field-operations'), api.get('/api/forests'), api.get('/api/zones')]); setProjects(p); setOps(o); setForests(f); setZones(z); if(f[0]&&!pForm.forestRegionId) setPForm(s=>({...s,forestRegionId:f[0].id})); } catch(e:any){ setErr(e.message);} }
  async function loadActs(id:string){ try{ setActivities(await api.get(`/api/restoration/projects/${id}/activities`)); } catch(e:any){ setErr(e.message);} }
  useEffect(()=>{ load(); },[]);
  useEffect(()=>{ if(selected) loadActs(selected.id); },[selected?.id]);

  async function createProject(e:React.FormEvent){ e.preventDefault(); setBusy(true); setErr(''); setMsg(''); try{
    const payload:any={name:pForm.name, forestRegionId:pForm.forestRegionId, zoneId:pForm.zoneId||null, startDate:new Date(pForm.startDate).toISOString(), targetAreaHa:+pForm.targetAreaHa, speciesPlanted:pForm.speciesPlanted||undefined, leadName:pForm.leadName||undefined, targetSurvivalRate:pForm.targetSurvivalRate?+pForm.targetSurvivalRate:undefined, description:pForm.description||undefined};
    const r=await api.post('/api/restoration/projects', payload); setMsg('Project created.'); setSelected(r); await load(); } catch(e:any){ setErr(e.message);} finally{ setBusy(false);} }
  async function addActivity(e:React.FormEvent){ e.preventDefault(); if(!selected) return; setBusy(true); setErr(''); try{
    await api.post(`/api/restoration/projects/${selected.id}/activities`, {activityType:aForm.activityType, performedAt:aForm.performedAt?new Date(aForm.performedAt).toISOString():undefined, team:aForm.team||undefined, seedlingsPlanted:aForm.seedlingsPlanted?+aForm.seedlingsPlanted:undefined, survivalCount:aForm.survivalCount?+aForm.survivalCount:undefined, notes:aForm.notes||undefined, areaPlantedHa:aForm.areaPlantedHa?+aForm.areaPlantedHa:undefined});
    setMsg('Activity added.'); setAForm({activityType:'PLANTING',performedAt:'',team:'',seedlingsPlanted:'',survivalCount:'',notes:'',areaPlantedHa:''}); await loadActs(selected.id); await load(); } catch(e:any){ setErr(e.message);} finally{ setBusy(false);} }
  async function createOp(e:React.FormEvent){ e.preventDefault(); setBusy(true); setErr(''); try{
    await api.post('/api/field-operations', {code:opForm.code||undefined, title:opForm.title, operationType:opForm.operationType, scheduledDate:new Date(opForm.scheduledDate).toISOString(), status:opForm.status, assignedTeam:opForm.assignedTeam||undefined, teamSize:opForm.teamSize?+opForm.teamSize:undefined, leadName:opForm.leadName||undefined, zoneId:opForm.zoneId||undefined, notes:opForm.notes||undefined});
    setMsg('Field operation created.'); setOpForm({code:'',title:'',operationType:'PATROL',scheduledDate:'',status:'PLANNED',assignedTeam:'',teamSize:'',leadName:'',zoneId:'',notes:''}); await load(); } catch(e:any){ setErr(e.message);} finally{ setBusy(false);} }

  return <Page title="Restoration & field ops" subtitle="Track restoration projects, planting/survival activities, and scheduled field operations.">
    {err && <Err msg={err}/>} {msg && <div className="notice" style={{marginBottom:14}}>{msg}</div>}
    <div className="grid two-even">
      <div className="card panel">
        <h3>New restoration project</h3>
        {!canWrite ? <div className="muted">Your role cannot create projects.</div> :
        <form onSubmit={createProject}>
          <div className="field"><label>Name</label><input value={pForm.name} onChange={e=>setPForm({...pForm,name:e.target.value})} required/></div>
          <div className="form-grid">
            <div className="field"><label>Forest region</label><select value={pForm.forestRegionId} onChange={e=>setPForm({...pForm,forestRegionId:e.target.value})} required><option value="">Select…</option>{forests.map(f=><option key={f.id} value={f.id}>{f.name}</option>)}</select></div>
            <div className="field"><label>Zone (optional)</label><select value={pForm.zoneId} onChange={e=>setPForm({...pForm,zoneId:e.target.value})}><option value="">None</option>{zones.map(z=><option key={z.id} value={z.id}>{z.name}</option>)}</select></div>
            <div className="field"><label>Start date</label><input type="datetime-local" value={pForm.startDate} onChange={e=>setPForm({...pForm,startDate:e.target.value})} required/></div>
            <div className="field"><label>Target area (ha)</label><input type="number" step="0.1" value={pForm.targetAreaHa} onChange={e=>setPForm({...pForm,targetAreaHa:e.target.value})} required/></div>
            <div className="field"><label>Lead</label><input value={pForm.leadName} onChange={e=>setPForm({...pForm,leadName:e.target.value})}/></div>
            <div className="field"><label>Target survival %</label><input type="number" step="0.1" value={pForm.targetSurvivalRate} onChange={e=>setPForm({...pForm,targetSurvivalRate:e.target.value})}/></div>
          </div>
          <div className="field"><label>Species planted</label><input value={pForm.speciesPlanted} onChange={e=>setPForm({...pForm,speciesPlanted:e.target.value})}/></div>
          <button className="btn btn-primary" disabled={busy}>Create project</button>
        </form>}
      </div>
      <div className="card panel">
        <h3>Project activities</h3>
        {!selected ? <div className="muted">Select a project to view/add activities.</div> : <>
          <div className="notice" style={{marginBottom:12}}><b>{selected.name}</b> — {num(selected.progressPct,0)}% planted ({num(selected.areaPlantedHa,1)}/{num(selected.targetAreaHa,1)} ha), survival {selected.currentSurvivalRate!=null?`${num(selected.currentSurvivalRate,0)}%`:'—'}</div>
          {canWrite && <form onSubmit={addActivity} style={{marginBottom:12}}>
            <div className="form-grid">
              <div className="field"><label>Type</label><select value={aForm.activityType} onChange={e=>setAForm({...aForm,activityType:e.target.value})}>{['SITE_PREPARATION','PLANTING','WATERING','WEEDING','SURVIVAL_MONITORING','FIREBREAK','MAINTENANCE','COMMUNITY_ENGAGEMENT','OTHER'].map(t=><option key={t}>{t}</option>)}</select></div>
              <div className="field"><label>Performed at</label><input type="datetime-local" value={aForm.performedAt} onChange={e=>setAForm({...aForm,performedAt:e.target.value})}/></div>
              <div className="field"><label>Seedlings planted</label><input type="number" value={aForm.seedlingsPlanted} onChange={e=>setAForm({...aForm,seedlingsPlanted:e.target.value})}/></div>
              <div className="field"><label>Survival count</label><input type="number" value={aForm.survivalCount} onChange={e=>setAForm({...aForm,survivalCount:e.target.value})}/></div>
            </div>
            <div className="field"><label>Notes</label><input value={aForm.notes} onChange={e=>setAForm({...aForm,notes:e.target.value})}/></div>
            <button className="btn btn-sm btn-primary" disabled={busy}>Add activity</button>
          </form>}
          <div className="scroll"><table><thead><tr><th>When</th><th>Type</th><th>Team</th><th>Seedlings</th><th>Survival</th></tr></thead><tbody>
            {activities.map(a=><tr key={a.id}><td>{fmtDate(a.performedAt)}</td><td>{a.activityType.replaceAll('_',' ')}</td><td className="muted">{a.team||'—'}</td><td>{a.seedlingsPlanted ?? '—'}</td><td>{a.survivalCount ?? '—'}</td></tr>)}
            {activities.length===0 && <tr><td colSpan={5} className="muted">No activities.</td></tr>}
          </tbody></table></div>
        </>}
      </div>
    </div>

    <div className="card panel" style={{marginTop:16}}>
      <h3>Projects</h3>
      <div className="scroll"><table><thead><tr><th>Name</th><th>Region</th><th>Status</th><th>Progress</th><th>Survival</th><th>Lead</th><th></th></tr></thead><tbody>
        {projects.map(p=><tr key={p.id} style={{cursor:'pointer'}} onClick={()=>setSelected(p)}><td>{p.name}</td><td className="muted">{p.forestRegionName}</td><td><Badge value={p.status}/></td><td>{num(p.progressPct,0)}%</td><td>{p.currentSurvivalRate!=null?`${num(p.currentSurvivalRate,0)}%`:'—'}</td><td className="muted">{p.leadName||'—'}</td><td><button className="btn btn-sm">Open</button></td></tr>)}
        {projects.length===0 && <tr><td colSpan={7} className="muted">No projects yet.</td></tr>}
      </tbody></table></div>
    </div>

    <div className="card panel" style={{marginTop:16}}>
      <h3>Field operations</h3>
      {canWrite && <form onSubmit={createOp} style={{marginBottom:14}}>
        <div className="form-grid">
          <div className="field"><label>Title</label><input value={opForm.title} onChange={e=>setOpForm({...opForm,title:e.target.value})} required/></div>
          <div className="field"><label>Code (optional)</label><input value={opForm.code} onChange={e=>setOpForm({...opForm,code:e.target.value})}/></div>
          <div className="field"><label>Type</label><select value={opForm.operationType} onChange={e=>setOpForm({...opForm,operationType:e.target.value})}>{['PATROL','PLANTING','MAINTENANCE','MONITORING','FIREBREAK','SURVEY','ENFORCEMENT_SUPPORT','COMMUNITY_ENGAGEMENT','OTHER'].map(t=><option key={t}>{t}</option>)}</select></div>
          <div className="field"><label>Scheduled</label><input type="datetime-local" value={opForm.scheduledDate} onChange={e=>setOpForm({...opForm,scheduledDate:e.target.value})} required/></div>
          <div className="field"><label>Zone</label><select value={opForm.zoneId} onChange={e=>setOpForm({...opForm,zoneId:e.target.value})}><option value="">None</option>{zones.map(z=><option key={z.id} value={z.id}>{z.name}</option>)}</select></div>
          <div className="field"><label>Team</label><input value={opForm.assignedTeam} onChange={e=>setOpForm({...opForm,assignedTeam:e.target.value})}/></div>
        </div>
        <button className="btn btn-primary" disabled={busy}>Create operation</button>
      </form>}
      <div className="scroll"><table><thead><tr><th>Code</th><th>Title</th><th>Type</th><th>Scheduled</th><th>Zone</th><th>Status</th></tr></thead><tbody>
        {ops.map(o=><tr key={o.id}><td className="muted">{o.code}</td><td>{o.title}</td><td>{o.operationType.replaceAll('_',' ')}</td><td>{fmtDate(o.scheduledDate)}</td><td className="muted">{o.zoneName||'—'}</td><td><Badge value={o.status}/></td></tr>)}
        {ops.length===0 && <tr><td colSpan={6} className="muted">No field operations.</td></tr>}
      </tbody></table></div>
    </div>
  </Page>;
}
