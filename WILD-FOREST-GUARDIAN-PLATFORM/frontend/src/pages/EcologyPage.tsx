import { useEffect, useState } from 'react';
import { api } from '../api';
import { Badge, Err, Loading, Page, Stat } from '../ui';
import { num } from '../util';

export function EcologyPage() {
  const [data, setData] = useState<any>(null);
  const [err, setErr] = useState('');
  useEffect(()=>{ api.get('/api/ecology/summary').then(setData).catch(e=>setErr(e.message)); },[]);
  if (err) return <Page title="Ecological health"><Err msg={err}/></Page>;
  if (!data) return <Page title="Ecological health"><Loading/></Page>;
  const ndvi = data.ndviSeries?.find((s:any)=>s.metricType==='NDVI');
  const soil = data.ndviSeries?.find((s:any)=>s.metricType==='SOIL_MOISTURE_PCT');
  const maxNdvi = Math.max(0.1, ...(ndvi?.points||[]).map((p:any)=>Number(p.value||0)));
  return <Page title="Ecological health" subtitle="Zone health indicators, vegetation/soil trends, fragmentation, and biodiversity trend signals.">
    <div className="grid stats" style={{gridTemplateColumns:'repeat(4,minmax(0,1fr))'}}>
      <Stat label="Average health score" value={num(data.averageHealthScore,0)} tone={data.averageHealthScore>=70?'ok':data.averageHealthScore>=45?'warn':'danger'} />
      <Stat label="Zones assessed" value={data.zones?.length||0} />
      <Stat label="Biodiversity trend" value={data.biodiversityTrend?.direction || '—'} tone={data.biodiversityTrend?.direction==='DECLINING'?'danger':data.biodiversityTrend?.direction==='INCREASING'?'ok':'warn'} />
      <Stat label="Trend confidence (R²)" value={num(data.biodiversityTrend?.r2,2)} note={`${data.biodiversityTrend?.months||0} months`} />
    </div>
    <div className="grid two-even">
      <div className="card panel">
        <h3>NDVI trend (recent)</h3>
        {!ndvi?.points?.length ? <div className="muted">No NDVI series.</div> :
          <div style={{display:'flex',alignItems:'flex-end',gap:10,height:200}}>
            {ndvi.points.slice(-12).map((p:any)=>(
              <div key={p.period} style={{flex:1,display:'flex',flexDirection:'column',alignItems:'center',gap:6}}>
                <div className="small muted">{num(p.value,2)}</div>
                <div style={{width:'100%',maxWidth:40,height:Math.max(6,(Number(p.value)/maxNdvi)*140),background:'#4f8f6a',borderRadius:'7px 7px 2px 2px'}}/>
                <div className="small muted" style={{fontSize:10}}>{String(p.period).slice(5)}</div>
              </div>
            ))}
          </div>}
      </div>
      <div className="card panel">
        <h3>Soil moisture trend (recent)</h3>
        {!soil?.points?.length ? <div className="muted">No soil moisture series.</div> :
          <div style={{display:'flex',alignItems:'flex-end',gap:10,height:200}}>
            {soil.points.slice(-12).map((p:any)=>{ const max=Math.max(1,...soil.points.map((x:any)=>+x.value||0)); return (
              <div key={p.period} style={{flex:1,display:'flex',flexDirection:'column',alignItems:'center',gap:6}}>
                <div className="small muted">{num(p.value,0)}</div>
                <div style={{width:'100%',maxWidth:40,height:Math.max(6,(Number(p.value)/max)*140),background:'#7aa7c7',borderRadius:'7px 7px 2px 2px'}}/>
                <div className="small muted" style={{fontSize:10}}>{String(p.period).slice(5)}</div>
              </div>
            );})}
          </div>}
      </div>
    </div>

    <div className="card panel" style={{marginTop:16}}>
      <h3>Zone health</h3>
      <div className="scroll"><table><thead><tr><th>Zone</th><th>Forest</th><th>NDVI</th><th>NDVI change</th><th>Observations</th><th>Pending changes</th><th>Fire risk</th><th>Score</th><th>Health</th></tr></thead><tbody>
        {(data.zones||[]).map((z:any)=>(<tr key={z.zoneId}><td>{z.zoneName}</td><td className="muted">{z.forestRegionName}</td><td>{z.ndviLatest ?? '—'}</td><td className={z.ndviChangePct<0?'':'muted'}>{z.ndviChangePct!=null?`${z.ndviChangePct}%`:'—'}</td><td>{z.observationCount} ({z.verifiedObservations} verified)</td><td>{z.openChanges}</td><td><Badge value={z.latestRisk||'UNKNOWN'}/></td><td>{num(z.healthScore,0)}</td><td><Badge value={z.healthLabel}/></td></tr>))}
      </tbody></table></div>
    </div>

    <div className="grid two-even" style={{marginTop:16}}>
      <div className="card panel">
        <h3>Fragmentation (proxy)</h3>
        <div className="scroll"><table><thead><tr><th>Region</th><th>Area (ha)</th><th>Zones</th><th>Edge density</th><th>Index</th></tr></thead><tbody>
          {(data.fragmentation||[]).map((f:any)=><tr key={f.forestRegionId}><td>{f.forestRegionName}</td><td>{num(f.areaHectares,0)}</td><td>{f.zoneCount}</td><td>{num(f.edgeDensityMetersPerHa,2)}</td><td>{num(f.fragmentationIndex,1)}<div className="small muted">{f.interpretation}</div></td></tr>)}
        </tbody></table></div>
      </div>
      <div className="card panel">
        <h3>Restoration progress</h3>
        <div className="scroll"><table><thead><tr><th>Project</th><th>Status</th><th>Progress</th><th>Survival</th></tr></thead><tbody>
          {(data.restoration||[]).map((r:any)=><tr key={r.projectId}><td>{r.name}</td><td><Badge value={r.status}/></td><td>{num(r.progressPct,0)}%<div className="small muted">{num(r.areaPlantedHa,1)} / {num(r.targetAreaHa,1)} ha</div></td><td>{r.survivalRate!=null?`${num(r.survivalRate,0)}%`:'—'}</td></tr>)}
          {(!data.restoration||data.restoration.length===0) && <tr><td colSpan={4} className="muted">No restoration projects.</td></tr>}
        </tbody></table></div>
      </div>
    </div>
    <div className="notice" style={{marginTop:16}}>{data.dataCaveat}</div>
  </Page>;
}
