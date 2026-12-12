import { useEffect, useState } from 'react';
import { api } from '../api';
import type { DashboardSummary } from '../types';
import { Badge, Err, Loading, Page, Stat } from '../ui';

export function DashboardPage() {
  const [d, setD] = useState<DashboardSummary|null>(null);
  const [err, setErr] = useState('');
  useEffect(()=>{ api.get('/api/dashboard/summary').then(setD).catch(e=>setErr(e.message)); },[]);
  if (err) return <Page title="Dashboard"><Err msg={err}/></Page>;
  if (!d) return <Page title="Dashboard"><Loading/></Page>;
  const maxTrend = Math.max(1, ...d.observationTrend.map((t:any)=>Number(t.value||0)));
  return <Page title="Dashboard" subtitle="Live operational view across forest regions, biodiversity, risk, and field response.">
    {d.demoData && <div className="notice" style={{marginBottom:16}}>Demo dataset loaded. Place names, metrics, and imagery marked synthetic/illustrative are for demonstration only.</div>}
    <div className="grid stats">
      <Stat label="Forest regions" value={d.forestRegions} />
      <Stat label="Observations (30d)" value={d.observationsLast30Days} note={`${d.observations} total recorded`} />
      <Stat label="Threatened species" value={d.threatenedSpecies} tone="warn" />
      <Stat label="Pending changes" value={d.pendingChanges} tone={d.pendingChanges? 'warn':'ok'} />
      <Stat label="High/extreme fire zones" value={d.highRiskZones} tone={d.highRiskZones? 'danger':'ok'} note="Estimate-based" />
      <Stat label="Open incidents" value={d.openIncidents} tone={d.openIncidents? 'danger':'ok'} />
    </div>
    <div className="grid two">
      <div className="card panel">
        <div className="panel-head"><h3>Observation activity (12 months)</h3><span className="pill">AI service: {d.aiServiceStatus}</span></div>
        {d.observationTrend.length===0 ? <div className="muted">No observation trend yet.</div> :
          <div style={{display:'flex',alignItems:'flex-end',gap:10,height:220,padding:'10px 0'}}>
            {d.observationTrend.map((t:any)=>(
              <div key={t.period} style={{flex:1,display:'flex',flexDirection:'column',alignItems:'center',gap:8}}>
                <div className="small muted">{t.value}</div>
                <div style={{width:'100%',maxWidth:46,height:Math.max(6,(Number(t.value)/maxTrend)*150),background:'linear-gradient(180deg,#7fb06a,#2f7a52)',borderRadius:'8px 8px 2px 2px'}}/>
                <div className="small muted" style={{fontSize:11}}>{String(t.period).slice(5)}</div>
              </div>
            ))}
          </div>}
        <div className="kpi-row" style={{marginTop:10}}>
          <div className="kpi"><div className="v">{d.activeRestorationProjects}</div><div className="l">Active restoration projects</div></div>
          <div className="kpi"><div className="v">{d.activeCameraTraps}</div><div className="l">Active camera traps</div></div>
          <div className="kpi"><div className="v">{d.unverifiedObservations}</div><div className="l">Observations awaiting verify</div></div>
          <div className="kpi"><div className="v">{d.latestAverageNdvi ?? '—'}</div><div className="l">Avg latest NDVI</div></div>
        </div>
      </div>
      <div className="card panel">
        <h3>Priority attention</h3>
        <div className="stack" style={{gap:0}}>
          {d.recentRisk.slice(0,4).map((r:any)=>(<div className="list-row" key={r.id}>
            <div><div className="list-title">{r.title}</div><div className="list-meta">{r.subtitle}</div></div>
            <Badge value={r.status}/>
          </div>))}
          {d.recentRisk.length===0 && <div className="muted">No fire-risk assessments yet.</div>}
        </div>
      </div>
    </div>
    <div className="grid two-even" style={{marginTop:16}}>
      <div className="card panel">
        <h3>Recent land-cover changes</h3>
        <table><thead><tr><th>Change</th><th>Detail</th><th>Status</th></tr></thead><tbody>
          {d.recentChanges.map((c:any)=>(<tr key={c.id}><td>{c.title}</td><td className="muted">{c.subtitle}</td><td><Badge value={c.status}/></td></tr>))}
          {d.recentChanges.length===0 && <tr><td colSpan={3} className="muted">No changes detected yet.</td></tr>}
        </tbody></table>
      </div>
      <div className="card panel">
        <h3>Recent incidents</h3>
        <table><thead><tr><th>Incident</th><th>Reference</th><th>Status</th></tr></thead><tbody>
          {d.recentIncidents.map((i:any)=>(<tr key={i.id}><td>{i.title}</td><td className="muted">{i.subtitle}</td><td><Badge value={i.status}/></td></tr>))}
          {d.recentIncidents.length===0 && <tr><td colSpan={3} className="muted">No incidents reported.</td></tr>}
        </tbody></table>
      </div>
    </div>
    <div className="notice" style={{marginTop:16}}>{d.riskDisclaimer}</div>
  </Page>;
}
