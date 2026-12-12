import { useEffect, useState } from 'react';
import { api } from '../api';
import type { FireAction, FireAssessment, Zone } from '../types';
import { Badge, Err, Loading, Page } from '../ui';
import { fmtDate, num } from '../util';
import { useAuth } from '../auth';

export function FirePage() {
  const { role } = useAuth();
  const canEstimate = role('ADMIN','CONSERVATION_OFFICER','RESEARCHER');
  const canAct = role('ADMIN','CONSERVATION_OFFICER');
  const [items, setItems] = useState<FireAssessment[]>([]);
  const [zones, setZones] = useState<Zone[]>([]);
  const [selected, setSelected] = useState<FireAssessment|null>(null);
  const [actions, setActions] = useState<FireAction[]>([]);
  const [err,setErr]=useState(''); const [msg,setMsg]=useState(''); const [busy,setBusy]=useState(false);
  const [form,setForm]=useState({zoneId:'', temperatureC:'34', humidityPct:'28', windSpeedKph:'18', vegetationMoisturePct:'22', droughtIndex:'0.7', recentRainfallMm:'0'});
  const [actionText,setActionText]=useState('');

  async function load(){ try{ const [a,z]=await Promise.all([api.get('/api/fire-risk'), api.get('/api/zones')]); setItems(a); setZones(z); if(z[0] && !form.zoneId) setForm(f=>({...f,zoneId:z[0].id})); } catch(e:any){ setErr(e.message);} }
  async function loadActions(id:string){ try{ setActions(await api.get(`/api/fire-risk/${id}/actions`)); } catch(e:any){ setErr(e.message);} }
  useEffect(()=>{ load(); },[]);
  useEffect(()=>{ if(selected) loadActions(selected.id); },[selected?.id]);

  async function estimate(e:React.FormEvent){ e.preventDefault(); setBusy(true); setErr(''); setMsg('');
    try{ const r=await api.post('/api/fire-risk/estimate',{zoneId:form.zoneId, temperatureC:+form.temperatureC, humidityPct:+form.humidityPct, windSpeedKph:+form.windSpeedKph, vegetationMoisturePct:+form.vegetationMoisturePct, droughtIndex:+form.droughtIndex, recentRainfallMm: form.recentRainfallMm===''?null:+form.recentRainfallMm}); setMsg(`Estimate created: ${r.riskLevel} (${r.riskScore}/100).`); setSelected(r); await load(); await loadActions(r.id); }
    catch(e:any){ setErr(e.message);} finally{ setBusy(false);} }
  async function addAction(e:React.FormEvent){ e.preventDefault(); if(!selected) return; setBusy(true); setErr('');
    try{ await api.post(`/api/fire-risk/${selected.id}/actions`, {action:actionText, actionStatus:'PLANNED'}); setActionText(''); await loadActions(selected.id); await load(); }
    catch(e:any){ setErr(e.message);} finally{ setBusy(false);} }
  async function setStatus(status:string){ if(!selected) return; try{ const r=await api.post(`/api/fire-risk/${selected.id}/status`, {status, note:`Status changed to ${status}`}); setSelected(r); await load(); } catch(e:any){ setErr(e.message);} }

  return <Page title="Fire risk" subtitle="Rule-based fire-risk estimates and response workflow. Estimates are for planning only; the system does not contact emergency services.">
    {err && <Err msg={err}/>} {msg && <div className="notice" style={{marginBottom:14}}>{msg}</div>}
    <div className="grid two-even">
      <div className="card panel">
        <h3>Estimate risk</h3>
        {!canEstimate ? <div className="muted">Admin/Officer/Researcher role required.</div> :
        <form onSubmit={estimate}>
          <div className="field"><label>Zone</label><select value={form.zoneId} onChange={e=>setForm({...form,zoneId:e.target.value})} required><option value="">Select zone…</option>{zones.map(z=><option key={z.id} value={z.id}>{z.name} ({z.forestRegionName})</option>)}</select></div>
          <div className="form-grid">
            <div className="field"><label>Temperature (°C)</label><input type="number" step="0.1" value={form.temperatureC} onChange={e=>setForm({...form,temperatureC:e.target.value})}/></div>
            <div className="field"><label>Humidity (%)</label><input type="number" step="0.1" value={form.humidityPct} onChange={e=>setForm({...form,humidityPct:e.target.value})}/></div>
            <div className="field"><label>Wind speed (kph)</label><input type="number" step="0.1" value={form.windSpeedKph} onChange={e=>setForm({...form,windSpeedKph:e.target.value})}/></div>
            <div className="field"><label>Vegetation moisture (%)</label><input type="number" step="0.1" value={form.vegetationMoisturePct} onChange={e=>setForm({...form,vegetationMoisturePct:e.target.value})}/></div>
            <div className="field"><label>Drought index (0-1)</label><input type="number" step="0.01" min="0" max="1" value={form.droughtIndex} onChange={e=>setForm({...form,droughtIndex:e.target.value})}/></div>
            <div className="field"><label>Recent rainfall (mm)</label><input type="number" step="0.1" value={form.recentRainfallMm} onChange={e=>setForm({...form,recentRainfallMm:e.target.value})}/></div>
          </div>
          <button className="btn btn-primary" disabled={busy}>Calculate estimate</button>
        </form>}
      </div>
      <div className="card panel">
        <h3>Selected assessment</h3>
        {!selected ? <div className="muted">Select an assessment from the table.</div> : <>
          <div className="kpi-row" style={{marginBottom:14}}>
            <div className="kpi"><div className="v">{num(selected.riskScore,0)}</div><div className="l">Risk score / 100</div></div>
            <div className="kpi"><div className="v"><Badge value={selected.riskLevel}/></div><div className="l">Level</div></div>
            <div className="kpi"><div className="v"><Badge value={selected.status}/></div><div className="l">Workflow</div></div>
          </div>
          <div className="small muted" style={{marginBottom:8}}>Zone: {selected.zoneName} · {fmtDate(selected.assessedAt)} · {selected.modelSource}</div>
          <div className="notice" style={{marginBottom:12}}>{selected.recommendations}</div>
          {canAct && <div className="toolbar" style={{marginBottom:12}}>
            <button className="btn btn-sm" onClick={()=>setStatus('MONITORING')}>Mark monitoring</button>
            <button className="btn btn-sm" onClick={()=>setStatus('RESPONSE_INITIATED')}>Response initiated</button>
            <button className="btn btn-sm" onClick={()=>setStatus('CLOSED')}>Close</button>
          </div>}
          <h4 style={{margin:'8px 0'}}>Response actions</h4>
          {actions.map(a=><div className="list-row" key={a.id}><div><div className="list-title">{a.action}</div><div className="list-meta">{a.performedBy} · {fmtDate(a.performedAt)}</div></div><Badge value={a.actionStatus}/></div>)}
          {actions.length===0 && <div className="muted small">No actions logged.</div>}
          {canAct && <form onSubmit={addAction} style={{marginTop:12}}><div className="field"><label>Add action</label><input value={actionText} onChange={e=>setActionText(e.target.value)} placeholder="e.g. Notify ranger team / check water points"/></div><button className="btn btn-sm btn-primary" disabled={busy||!actionText}>Add action</button></form>}
        </>}
      </div>
    </div>

    <div className="card panel" style={{marginTop:16}}>
      <h3>Assessments</h3>
      {items.length===0 ? <Loading/> : <div className="scroll"><table><thead><tr><th>Assessed</th><th>Zone</th><th>Risk</th><th>Score</th><th>Workflow</th><th>Model</th><th></th></tr></thead><tbody>
        {items.map(a=><tr key={a.id} onClick={()=>setSelected(a)} style={{cursor:'pointer'}}><td>{fmtDate(a.assessedAt)}</td><td>{a.zoneName}</td><td><Badge value={a.riskLevel}/></td><td>{num(a.riskScore,0)}</td><td><Badge value={a.status}/></td><td className="muted small">{a.modelSource}</td><td><button className="btn btn-sm" onClick={(e)=>{e.stopPropagation(); setSelected(a);}}>Open</button></td></tr>)}
      </tbody></table></div>}
    </div>
  </Page>;
}
