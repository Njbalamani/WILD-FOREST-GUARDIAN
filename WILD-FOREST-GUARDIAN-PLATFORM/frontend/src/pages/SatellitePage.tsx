import { useEffect, useState } from 'react';
import { api } from '../api';
import type { ChangeItem, ImageItem } from '../types';
import { Badge, Err, Loading, Page } from '../ui';
import { fmtDate, num } from '../util';
import { useAuth } from '../auth';

export function SatellitePage() {
  const { role } = useAuth();
  const canUpload = role('ADMIN','CONSERVATION_OFFICER','RESEARCHER','FIELD_WORKER');
  const canAnalyze = role('ADMIN','CONSERVATION_OFFICER','RESEARCHER');
  const [images, setImages] = useState<ImageItem[]>([]);
  const [changes, setChanges] = useState<ChangeItem[]>([]);
  const [err, setErr] = useState(''); const [loading, setLoading] = useState(true);
  const [file, setFile] = useState<File|null>(null);
  const [form, setForm] = useState({title:'', sourceType:'SATELLITE', captureDate:'', cloudCoverPct:'', sensor:'', minLon:'75.10',minLat:'12.60',maxLon:'75.20',maxLat:'12.70'});
  const [analyze, setAnalyze] = useState({beforeImageId:'', afterImageId:''});
  const [msg, setMsg] = useState(''); const [busy, setBusy] = useState(false);

  async function load(){ setLoading(true); try { const [i,c] = await Promise.all([api.get('/api/satellite/images'), api.get('/api/satellite/changes')]); setImages(i); setChanges(c); }
    catch(e:any){ setErr(e.message); } finally { setLoading(false); } }
  useEffect(()=>{ load(); },[]);

  async function upload(e:React.FormEvent){
    e.preventDefault(); if(!file) return setErr('Select an image file.');
    setBusy(true); setErr(''); setMsg('');
    try {
      const fd = new FormData();
      fd.append('file', file); fd.append('title', form.title); fd.append('sourceType', form.sourceType);
      fd.append('captureDate', new Date(form.captureDate).toISOString());
      if(form.cloudCoverPct) fd.append('cloudCoverPct', form.cloudCoverPct);
      if(form.sensor) fd.append('sensor', form.sensor);
      const footprint = {type:'Polygon', coordinates:[[[+form.minLon,+form.minLat],[+form.maxLon,+form.minLat],[+form.maxLon,+form.maxLat],[+form.minLon,+form.maxLat],[+form.minLon,+form.minLat]]]};
      fd.append('footprint', JSON.stringify(footprint));
      await api.upload('/api/satellite/images', fd);
      setMsg('Image uploaded.'); setFile(null); setForm(f=>({...f,title:''})); await load();
    } catch(e:any){ setErr(e.message); } finally { setBusy(false); }
  }

  async function runAnalyze(e:React.FormEvent){
    e.preventDefault(); setBusy(true); setErr(''); setMsg('');
    try { await api.post('/api/satellite/changes/analyze', analyze); setMsg('Change analysis complete.'); await load(); }
    catch(e:any){ setErr(e.message); } finally { setBusy(false); }
  }

  async function review(id:string, status:string){
    const note = window.prompt('Review note (optional):') || '';
    try { await api.post(`/api/satellite/changes/${id}/review`, {status, note}); await load(); }
    catch(e:any){ setErr(e.message); }
  }

  return <Page title="Satellite & land-cover" subtitle="Upload imagery, compare before/after scenes, and review detected land-cover changes.">
    {err && <Err msg={err}/>} {msg && <div className="notice" style={{marginBottom:14}}>{msg}</div>}
    <div className="grid two-even">
      <div className="card panel">
        <h3>Upload imagery</h3>
        {!canUpload ? <div className="muted">Your role does not allow uploads.</div> :
        <form onSubmit={upload}>
          <div className="field"><label>Title</label><input value={form.title} onChange={e=>setForm({...form,title:e.target.value})} required/></div>
          <div className="form-grid">
            <div className="field"><label>Source</label><select value={form.sourceType} onChange={e=>setForm({...form,sourceType:e.target.value})}><option>SATELLITE</option><option>DRONE</option></select></div>
            <div className="field"><label>Capture date/time</label><input type="datetime-local" value={form.captureDate} onChange={e=>setForm({...form,captureDate:e.target.value})} required/></div>
            <div className="field"><label>Sensor</label><input value={form.sensor} onChange={e=>setForm({...form,sensor:e.target.value})}/></div>
            <div className="field"><label>Cloud cover %</label><input type="number" step="0.1" value={form.cloudCoverPct} onChange={e=>setForm({...form,cloudCoverPct:e.target.value})}/></div>
          </div>
          <div className="form-grid">
            <div className="field"><label>Min lon</label><input value={form.minLon} onChange={e=>setForm({...form,minLon:e.target.value})}/></div>
            <div className="field"><label>Min lat</label><input value={form.minLat} onChange={e=>setForm({...form,minLat:e.target.value})}/></div>
            <div className="field"><label>Max lon</label><input value={form.maxLon} onChange={e=>setForm({...form,maxLon:e.target.value})}/></div>
            <div className="field"><label>Max lat</label><input value={form.maxLat} onChange={e=>setForm({...form,maxLat:e.target.value})}/></div>
          </div>
          <div className="field"><label>Image file (PNG/JPEG/WEBP)</label><input type="file" accept="image/png,image/jpeg,image/webp" onChange={e=>setFile(e.target.files?.[0]||null)}/></div>
          <button className="btn btn-primary" disabled={busy}>{busy?'Working…':'Upload image'}</button>
        </form>}
      </div>
      <div className="card panel">
        <h3>Run change detection</h3>
        {!canAnalyze ? <div className="muted">Your role does not allow analysis.</div> :
        <form onSubmit={runAnalyze}>
          <div className="field"><label>Before image</label><select value={analyze.beforeImageId} onChange={e=>setAnalyze({...analyze,beforeImageId:e.target.value})} required>
            <option value="">Select image…</option>{images.map(i=><option key={i.id} value={i.id}>{i.title} ({fmtDate(i.captureDate)})</option>)}
          </select></div>
          <div className="field"><label>After image</label><select value={analyze.afterImageId} onChange={e=>setAnalyze({...analyze,afterImageId:e.target.value})} required>
            <option value="">Select image…</option>{images.map(i=><option key={i.id} value={i.id}>{i.title} ({fmtDate(i.captureDate)})</option>)}
          </select></div>
          <div className="notice" style={{marginBottom:12}}>Analysis is an illustrative deterministic heuristic (not a trained land-cover model). Results require human review.</div>
          <button className="btn btn-primary" disabled={busy || images.length<2}>Analyze change</button>
        </form>}
      </div>
    </div>

    <div className="card panel" style={{marginTop:16}}>
      <h3>Images</h3>
      {loading? <Loading/> : <div className="scroll"><table><thead><tr><th>Title</th><th>Source</th><th>Captured</th><th>Sensor</th><th>Size</th><th></th></tr></thead><tbody>
        {images.map(i=>(<tr key={i.id}><td>{i.title}<div className="small muted">{i.dataSource}</div></td><td>{i.sourceType}</td><td>{fmtDate(i.captureDate)}</td><td className="muted">{i.sensor||'—'}</td><td className="muted">{i.sizeBytes?Math.round(i.sizeBytes/1024)+' KB':'—'}</td>
          <td><a className="btn btn-sm" href={`/api/satellite/images/${i.id}/content`} target="_blank" rel="noreferrer">View</a></td></tr>))}
        {images.length===0 && <tr><td colSpan={6} className="muted">No images uploaded yet.</td></tr>}
      </tbody></table></div>}
    </div>

    <div className="card panel" style={{marginTop:16}}>
      <h3>Detected changes</h3>
      <div className="scroll"><table><thead><tr><th>Detected</th><th>Type</th><th>Severity</th><th>Area (ha)</th><th>Confidence</th><th>Status</th><th>Summary</th><th></th></tr></thead><tbody>
        {changes.map(c=>(<tr key={c.id}><td>{fmtDate(c.detectedAt)}</td><td>{c.changeType?.replaceAll('_',' ')}</td><td><Badge value={c.severity}/></td><td>{num(c.affectedAreaHa)}</td><td>{num(c.confidence*100,0)}%</td><td><Badge value={c.status}/></td><td className="muted" style={{maxWidth:320}}>{c.summary}</td>
          <td>{canAnalyze && c.status==='PENDING_REVIEW' && <div className="toolbar"><button className="btn btn-sm" onClick={()=>review(c.id,'CONFIRMED')}>Confirm</button><button className="btn btn-sm" onClick={()=>review(c.id,'REJECTED')}>Reject</button></div>}</td></tr>))}
        {changes.length===0 && <tr><td colSpan={8} className="muted">No changes yet.</td></tr>}
      </tbody></table></div>
    </div>
  </Page>;
}
