import { useEffect, useState } from 'react';
import { api } from '../api';
import type { CameraTrap, Observation, Species } from '../types';
import { Badge, Err, Page } from '../ui';
import { fmtDate } from '../util';
import { useAuth } from '../auth';

export function BiodiversityPage() {
  const { role } = useAuth();
  const canManage = role('ADMIN','CONSERVATION_OFFICER');
  const canRecord = role('ADMIN','CONSERVATION_OFFICER','RESEARCHER','FIELD_WORKER');
  const canVerify = role('ADMIN','CONSERVATION_OFFICER','RESEARCHER');
  const [species, setSpecies] = useState<Species[]>([]);
  const [obs, setObs] = useState<Observation[]>([]);
  const [cams, setCams] = useState<CameraTrap[]>([]);
  const [err, setErr] = useState(''); const [msg, setMsg] = useState(''); const [busy, setBusy] = useState(false);
  const [spForm, setSpForm] = useState({scientificName:'', commonName:'', iucnStatus:'LC', habitatNotes:'', conservationPriority:'MEDIUM'});
  const [obForm, setObForm] = useState({speciesId:'', observedAt:'', count:'1', method:'DIRECT_SIGHTING', confidence:'0.8', notes:'', lat:'12.62', lon:'75.12'});
  const [classify, setClassify] = useState<{id:string; file:File|null}>({id:'', file:null});

  async function load() {
    try { const [s,o,c] = await Promise.all([api.get('/api/species'), api.get('/api/observations'), api.get('/api/camera-traps')]); setSpecies(s); setObs(o); setCams(c); }
    catch(e:any){ setErr(e.message); }
  }
  useEffect(()=>{ load(); },[]);

  async function createSpecies(e:React.FormEvent){ e.preventDefault(); setBusy(true); setErr(''); setMsg('');
    try { await api.post('/api/species', spForm); setMsg('Species registered.'); setSpForm({scientificName:'',commonName:'',iucnStatus:'LC',habitatNotes:'',conservationPriority:'MEDIUM'}); await load(); }
    catch(e:any){ setErr(e.message);} finally{setBusy(false);} }
  async function createObs(e:React.FormEvent){ e.preventDefault(); setBusy(true); setErr(''); setMsg('');
    try { await api.post('/api/observations', { speciesId:obForm.speciesId, observedAt: obForm.observedAt?new Date(obForm.observedAt).toISOString():undefined, count:Number(obForm.count), method:obForm.method, confidence: obForm.confidence?Number(obForm.confidence):undefined, notes:obForm.notes||undefined, location:{type:'Point', coordinates:[Number(obForm.lon), Number(obForm.lat)]}}); setMsg('Observation recorded.'); await load(); }
    catch(e:any){ setErr(e.message);} finally{setBusy(false);} }
  async function verifyObs(id:string){ try { await api.post(`/api/observations/${id}/verify`, {verified:true}); await load(); } catch(e:any){ setErr(e.message);} }
  async function runClassify(e:React.FormEvent){ e.preventDefault(); if(!classify.id||!classify.file) return setErr('Select a camera trap and image.');
    setBusy(true); setErr(''); setMsg(''); try { const fd=new FormData(); fd.append('file', classify.file); const r=await api.upload(`/api/camera-traps/${classify.id}/classify`, fd); setMsg(`Classification: ${r.label} (${Math.round((r.confidence||0)*100)}%). ${r.limitation||''}`); await load(); } catch(e:any){ setErr(e.message);} finally{setBusy(false);} }
  async function verifyCam(id:string){ const speciesId = window.prompt('Enter species ID to confirm (copy from Species table):'); if(!speciesId) return;
    try { await api.post(`/api/camera-traps/${id}/verify`, {speciesId, note:'Verified in UI'}); await load(); } catch(e:any){ setErr(e.message);} }

  return <Page title="Biodiversity" subtitle="Species registry, field observations, and camera-trap classifications (human verification required).">
    {err && <Err msg={err}/>} {msg && <div className="notice" style={{marginBottom:14}}>{msg}</div>}
    <div className="grid two-even">
      <div className="card panel">
        <h3>Register species</h3>
        {!canManage ? <div className="muted">Admin/Officer role required.</div> :
        <form onSubmit={createSpecies}>
          <div className="form-grid">
            <div className="field"><label>Scientific name</label><input value={spForm.scientificName} onChange={e=>setSpForm({...spForm,scientificName:e.target.value})} required/></div>
            <div className="field"><label>Common name</label><input value={spForm.commonName} onChange={e=>setSpForm({...spForm,commonName:e.target.value})} required/></div>
            <div className="field"><label>IUCN status</label><select value={spForm.iucnStatus} onChange={e=>setSpForm({...spForm,iucnStatus:e.target.value})}>{['LC','NT','VU','EN','CR','EW','EX','DD','NE'].map(s=><option key={s}>{s}</option>)}</select></div>
            <div className="field"><label>Conservation priority</label><input value={spForm.conservationPriority} onChange={e=>setSpForm({...spForm,conservationPriority:e.target.value})}/></div>
          </div>
          <div className="field"><label>Habitat notes</label><input value={spForm.habitatNotes} onChange={e=>setSpForm({...spForm,habitatNotes:e.target.value})}/></div>
          <button className="btn btn-primary" disabled={busy}>Add species</button>
        </form>}
      </div>
      <div className="card panel">
        <h3>Record observation</h3>
        {!canRecord ? <div className="muted">Your role cannot record observations.</div> :
        <form onSubmit={createObs}>
          <div className="field"><label>Species</label><select value={obForm.speciesId} onChange={e=>setObForm({...obForm,speciesId:e.target.value})} required><option value="">Select…</option>{species.map(s=><option key={s.id} value={s.id}>{s.commonName} ({s.iucnStatus})</option>)}</select></div>
          <div className="form-grid">
            <div className="field"><label>Observed at</label><input type="datetime-local" value={obForm.observedAt} onChange={e=>setObForm({...obForm,observedAt:e.target.value})}/></div>
            <div className="field"><label>Count</label><input type="number" min="1" value={obForm.count} onChange={e=>setObForm({...obForm,count:e.target.value})}/></div>
            <div className="field"><label>Method</label><select value={obForm.method} onChange={e=>setObForm({...obForm,method:e.target.value})}>{['DIRECT_SIGHTING','CAMERA_TRAP','TRACK_SIGN','ACOUSTIC','FIELD_SURVEY','DRONE_SURVEY','OTHER'].map(m=><option key={m}>{m}</option>)}</select></div>
            <div className="field"><label>Confidence (0-1)</label><input type="number" step="0.01" min="0" max="1" value={obForm.confidence} onChange={e=>setObForm({...obForm,confidence:e.target.value})}/></div>
            <div className="field"><label>Longitude</label><input value={obForm.lon} onChange={e=>setObForm({...obForm,lon:e.target.value})}/></div>
            <div className="field"><label>Latitude</label><input value={obForm.lat} onChange={e=>setObForm({...obForm,lat:e.target.value})}/></div>
          </div>
          <div className="field"><label>Notes</label><input value={obForm.notes} onChange={e=>setObForm({...obForm,notes:e.target.value})}/></div>
          <button className="btn btn-primary" disabled={busy}>Save observation</button>
        </form>}
      </div>
    </div>

    <div className="card panel" style={{marginTop:16}}>
      <h3>Species</h3>
      <div className="scroll"><table><thead><tr><th>Common name</th><th>Scientific name</th><th>IUCN</th><th>Threatened</th><th>Observations</th><th>ID</th></tr></thead><tbody>
        {species.map(s=><tr key={s.id}><td>{s.commonName}</td><td className="muted"><i>{s.scientificName}</i></td><td><Badge value={s.iucnStatus}/></td><td>{s.threatened?'Yes':'No'}</td><td>{s.observationCount}</td><td className="small muted">{s.id}</td></tr>)}
        {species.length===0 && <tr><td colSpan={6} className="muted">No species yet.</td></tr>}
      </tbody></table></div>
    </div>

    <div className="card panel" style={{marginTop:16}}>
      <h3>Observations</h3>
      <div className="scroll"><table><thead><tr><th>When</th><th>Species</th><th>Count</th><th>Method</th><th>Confidence</th><th>Status</th><th></th></tr></thead><tbody>
        {obs.map(o=><tr key={o.id}><td>{fmtDate(o.observedAt)}</td><td>{o.species?.commonName || '—'}{o.locationObscured && <span className="small muted"> (approx.)</span>}</td><td>{o.count}</td><td className="muted">{o.method}</td><td>{o.confidence!=null?Math.round(o.confidence*100)+'%':'—'}</td><td><Badge value={o.verified?'VERIFIED':'PENDING'}/></td><td>{canVerify && !o.verified && <button className="btn btn-sm" onClick={()=>verifyObs(o.id)}>Verify</button>}</td></tr>)}
        {obs.length===0 && <tr><td colSpan={7} className="muted">No observations yet.</td></tr>}
      </tbody></table></div>
    </div>

    <div className="grid two-even" style={{marginTop:16}}>
      <div className="card panel">
        <h3>Camera traps</h3>
        <div className="scroll"><table><thead><tr><th>Name</th><th>Forest</th><th>Status</th><th>Label</th><th></th></tr></thead><tbody>
          {cams.map(c=><tr key={c.id}><td>{c.name}{c.sensitive && <span className="small muted"> (sensitive)</span>}</td><td className="muted">{c.forestRegionName}</td><td><Badge value={c.classificationStatus||'PENDING'}/></td><td className="muted">{c.classifiedLabel||'—'}</td><td>{canVerify && c.classificationStatus==='PREDICTED' && <button className="btn btn-sm" onClick={()=>verifyCam(c.id)}>Verify</button>}</td></tr>)}
          {cams.length===0 && <tr><td colSpan={5} className="muted">No camera traps.</td></tr>}
        </tbody></table></div>
      </div>
      <div className="card panel">
        <h3>Classify camera-trap image</h3>
        {!canRecord ? <div className="muted">Your role cannot classify images.</div> :
        <form onSubmit={runClassify}>
          <div className="field"><label>Camera trap</label><select value={classify.id} onChange={e=>setClassify({...classify,id:e.target.value})} required><option value="">Select…</option>{cams.map(c=><option key={c.id} value={c.id}>{c.name}</option>)}</select></div>
          <div className="field"><label>Image</label><input type="file" accept="image/*" onChange={e=>setClassify({...classify,file:e.target.files?.[0]||null})}/></div>
          <div className="notice" style={{marginBottom:12}}>Model is a demo colour/texture heuristic, not a trained wildlife classifier. Human review is mandatory.</div>
          <button className="btn btn-primary" disabled={busy}>Run classification</button>
        </form>}
      </div>
    </div>
  </Page>;
}
