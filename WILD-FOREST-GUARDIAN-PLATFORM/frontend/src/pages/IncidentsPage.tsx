import { useEffect, useState } from 'react';
import { api } from '../api';
import type { Evidence, Incident, IncidentNote, Zone } from '../types';
import { Badge, Err, Page } from '../ui';
import { fmtDate } from '../util';
import { useAuth } from '../auth';

export function IncidentsPage() {
  const { role } = useAuth();
  const canCreate = role('ADMIN','CONSERVATION_OFFICER','FIELD_WORKER');
  const canManage = role('ADMIN','CONSERVATION_OFFICER');
  const [items, setItems] = useState<Incident[]>([]);
  const [zones, setZones] = useState<Zone[]>([]);
  const [selected, setSelected] = useState<Incident|null>(null);
  const [notes, setNotes] = useState<IncidentNote[]>([]);
  const [evidence, setEvidence] = useState<Evidence[]>([]);
  const [err,setErr]=useState(''); const [msg,setMsg]=useState(''); const [busy,setBusy]=useState(false);
  const [form,setForm]=useState({category:'ILLEGAL_LOGGING', title:'', description:'', severity:'MEDIUM', zoneId:'', confidential:false, lat:'12.62', lon:'75.12'});
  const [note,setNote]=useState('');
  const [file,setFile]=useState<File|null>(null);
  const [desc,setDesc]=useState('');

  async function load(){ try{ const [i,z]=await Promise.all([api.get('/api/incidents'), api.get('/api/zones')]); setItems(i); setZones(z); } catch(e:any){ setErr(e.message);} }
  async function loadDetail(id:string){ try{ const [n,e]=await Promise.all([api.get(`/api/incidents/${id}/notes`), api.get(`/api/incidents/${id}/evidence`)]); setNotes(n); setEvidence(e);} catch(e:any){ setErr(e.message);} }
  useEffect(()=>{ load(); },[]);
  useEffect(()=>{ if(selected) loadDetail(selected.id); },[selected?.id]);

  async function create(e:React.FormEvent){ e.preventDefault(); setBusy(true); setErr(''); setMsg(''); try{
    const r=await api.post('/api/incidents',{category:form.category,title:form.title,description:form.description,severity:form.severity,zoneId:form.zoneId||undefined,confidential:form.confidential,location:{type:'Point',coordinates:[+form.lon,+form.lat]}});
    setMsg(`Incident ${r.referenceCode} reported.`); setForm(f=>({...f,title:'',description:''})); setSelected(r); await load(); } catch(e:any){ setErr(e.message);} finally{ setBusy(false);} }
  async function updateStatus(status:string){ if(!selected) return; try{ const r=await api.put(`/api/incidents/${selected.id}`, {status, severity:selected.severity}); setSelected(r); await load(); } catch(e:any){ setErr(e.message);} }
  async function addNote(e:React.FormEvent){ e.preventDefault(); if(!selected||!note) return; try{ await api.post(`/api/incidents/${selected.id}/notes`, {note}); setNote(''); await loadDetail(selected.id); await load(); } catch(e:any){ setErr(e.message);} }
  async function uploadEvidence(e:React.FormEvent){ e.preventDefault(); if(!selected||!file) return; setBusy(true); try{ const fd=new FormData(); fd.append('file', file); if(desc) fd.append('description', desc); await api.upload(`/api/incidents/${selected.id}/evidence?description=${encodeURIComponent(desc||'')}`, fd); setFile(null); setDesc(''); await loadDetail(selected.id); await load(); } catch(e:any){ setErr(e.message);} finally{ setBusy(false);} }

  return <Page title="Incidents" subtitle="Report, triage, and investigate conservation incidents with notes and evidence.">
    {err && <Err msg={err}/>} {msg && <div className="notice" style={{marginBottom:14}}>{msg}</div>}
    <div className="grid two-even">
      <div className="card panel">
        <h3>Report incident</h3>
        {!canCreate ? <div className="muted">Your role cannot report incidents.</div> :
        <form onSubmit={create}>
          <div className="form-grid">
            <div className="field"><label>Category</label><select value={form.category} onChange={e=>setForm({...form,category:e.target.value})}>{['ILLEGAL_LOGGING','ENCROACHMENT','POACHING_SUSPICION','FIRE_OUTBREAK','WILDLIFE_INJURY','HUMAN_WILDLIFE_CONFLICT','POLLUTION','TRAIL_DAMAGE','OTHER'].map(c=><option key={c}>{c}</option>)}</select></div>
            <div className="field"><label>Severity</label><select value={form.severity} onChange={e=>setForm({...form,severity:e.target.value})}>{['LOW','MODERATE','HIGH','CRITICAL'].map(s=><option key={s}>{s}</option>)}</select></div>
          </div>
          <div className="field"><label>Title</label><input value={form.title} onChange={e=>setForm({...form,title:e.target.value})} required/></div>
          <div className="field"><label>Description</label><textarea rows={4} value={form.description} onChange={e=>setForm({...form,description:e.target.value})} required/></div>
          <div className="form-grid">
            <div className="field"><label>Zone</label><select value={form.zoneId} onChange={e=>setForm({...form,zoneId:e.target.value})}><option value="">None</option>{zones.map(z=><option key={z.id} value={z.id}>{z.name}</option>)}</select></div>
            <div className="field"><label>Confidential</label><select value={String(form.confidential)} onChange={e=>setForm({...form,confidential:e.target.value==='true'})}><option value="false">No</option><option value="true">Yes (restricted)</option></select></div>
            <div className="field"><label>Longitude</label><input value={form.lon} onChange={e=>setForm({...form,lon:e.target.value})}/></div>
            <div className="field"><label>Latitude</label><input value={form.lat} onChange={e=>setForm({...form,lat:e.target.value})}/></div>
          </div>
          <button className="btn btn-primary" disabled={busy}>Report incident</button>
        </form>}
      </div>
      <div className="card panel">
        <h3>Incident detail</h3>
        {!selected ? <div className="muted">Select an incident.</div> : <>
          <div style={{marginBottom:10}}><div className="list-title">{selected.referenceCode} — {selected.title}</div><div className="list-meta">{selected.category.replaceAll('_',' ')} · reported by {selected.reportedBy}</div></div>
          <div className="toolbar" style={{marginBottom:10}}><Badge value={selected.severity}/><Badge value={selected.status}/>{selected.confidential && <Badge value="CONFIDENTIAL"/>}</div>
          <p className="muted" style={{marginBottom:12,lineHeight:1.7}}>{selected.description}</p>
          {canManage && <div className="toolbar" style={{marginBottom:12}}>
            <button className="btn btn-sm" onClick={()=>updateStatus('TRIAGED')}>Triage</button>
            <button className="btn btn-sm" onClick={()=>updateStatus('INVESTIGATING')}>Investigate</button>
            <button className="btn btn-sm" onClick={()=>updateStatus('RESOLVED')}>Resolve</button>
            <button className="btn btn-sm" onClick={()=>updateStatus('CLOSED')}>Close</button>
          </div>}
          <h4 style={{margin:'8px 0'}}>Notes</h4>
          {notes.map(n=><div className="list-row" key={n.id}><div><div className="list-title">{n.author}</div><div className="list-meta">{n.note}</div></div><div className="small muted">{fmtDate(n.createdAt)}</div></div>)}
          {notes.length===0 && <div className="muted small">No notes.</div>}
          {canCreate && <form onSubmit={addNote} style={{marginTop:10}}><div className="field"><label>Add note</label><input value={note} onChange={e=>setNote(e.target.value)}/></div><button className="btn btn-sm">Add note</button></form>}
          <h4 style={{margin:'14px 0 8px'}}>Evidence</h4>
          {evidence.map(ev=><div className="list-row" key={ev.id}><div><div className="list-title">{ev.originalName||'Evidence'}</div><div className="list-meta">{ev.description||ev.contentType||'—'}</div></div><div>{ev.fileAvailable && <a className="btn btn-sm" href={`/api/incidents/evidence/${ev.id}/content`} target="_blank" rel="noreferrer">Open</a>}</div></div>)}
          {evidence.length===0 && <div className="muted small">No evidence.</div>}
          {canCreate && <form onSubmit={uploadEvidence} style={{marginTop:10}}><div className="field"><label>Upload evidence</label><input type="file" onChange={e=>setFile(e.target.files?.[0]||null)}/></div><div className="field"><label>Description</label><input value={desc} onChange={e=>setDesc(e.target.value)}/></div><button className="btn btn-sm" disabled={busy||!file}>Upload</button></form>}
        </>}
      </div>
    </div>
    <div className="card panel" style={{marginTop:16}}>
      <h3>All incidents</h3>
      <div className="scroll"><table><thead><tr><th>Ref</th><th>Title</th><th>Category</th><th>Severity</th><th>Status</th><th>Reported</th><th></th></tr></thead><tbody>
        {items.map(i=><tr key={i.id} onClick={()=>setSelected(i)} style={{cursor:'pointer'}}><td className="muted">{i.referenceCode}</td><td>{i.title}{i.confidential && <span className="small muted"> (confidential)</span>}</td><td className="muted">{i.category.replaceAll('_',' ')}</td><td><Badge value={i.severity}/></td><td><Badge value={i.status}/></td><td className="muted">{fmtDate(i.reportedAt)}</td><td><button className="btn btn-sm">Open</button></td></tr>)}
        {items.length===0 && <tr><td colSpan={7} className="muted">No incidents.</td></tr>}
      </tbody></table></div>
    </div>
  </Page>;
}
