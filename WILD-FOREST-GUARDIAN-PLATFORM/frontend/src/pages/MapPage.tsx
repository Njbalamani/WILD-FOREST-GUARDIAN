import { useEffect, useMemo, useState } from 'react';
import { MapContainer, TileLayer, GeoJSON, useMap } from 'react-leaflet';
import L from 'leaflet';
import { api } from '../api';
import type { MapFeatureCollection } from '../types';
import { Page, Loading, Err } from '../ui';

const layerMeta: Record<string,{label:string;color:string;fill?:string}> = {
  forests:{label:'Forest regions',color:'#1f6b45',fill:'#2f7a52'},
  zones:{label:'Conservation zones',color:'#4f8f6a',fill:'#8fbe97'},
  observations:{label:'Wildlife observations',color:'#c47a1a'},
  cameras:{label:'Camera traps',color:'#4a6fa5'},
  changes:{label:'Land-cover changes',color:'#d05a3a',fill:'#e07a5f'},
  incidents:{label:'Incidents',color:'#b23b2f'},
  fire:{label:'Fire risk',color:'#e08a1a',fill:'#f2b24d'},
  restoration:{label:'Restoration projects',color:'#3a8f7a',fill:'#7bc4ad'},
};

function Fit({data}:{data:any}) {
  const map = useMap();
  useEffect(()=>{ if(!data?.features?.length) return; try { const layer = L.geoJSON(data); const b = layer.getBounds(); if (b.isValid()) map.fitBounds(b.pad(0.15)); } catch {} }, [data, map]);
  return null;
}

export function MapPage() {
  const [data, setData] = useState<MapFeatureCollection|null>(null);
  const [err, setErr] = useState('');
  const [enabled, setEnabled] = useState<Record<string,boolean>>({forests:true,zones:true,observations:true,cameras:true,changes:true,incidents:true,fire:true,restoration:true});
  const [selected, setSelected] = useState<any>(null);
  useEffect(()=>{ api.get('/api/map/features').then(setData).catch(e=>setErr(e.message)); },[]);
  const filtered = useMemo(()=>{
    if (!data) return null;
    return { ...data, features: data.features.filter((f:any)=>enabled[f.properties?.layer]) };
  }, [data, enabled]);
  function style(feature:any) {
    const layer = feature?.properties?.layer;
    const m = layerMeta[layer] || {color:'#666',fill:'#999'};
    const risk = feature?.properties?.riskLevel;
    const sev = feature?.properties?.severity;
    let color = m.color; let fill = m.fill || m.color;
    if (layer==='fire') { fill = risk==='EXTREME'?'#c0392b':risk==='HIGH'?'#e07a2f':risk==='MODERATE'?'#f2c14e':'#7fb06a'; color = fill; }
    if (layer==='changes') { fill = sev==='CRITICAL'?'#b83d2c':sev==='HIGH'?'#dc5f3a':sev==='MODERATE'?'#e39a3b':'#88a86a'; color = fill; }
    return { color, weight: layer==='forests'?2:1.5, fillColor: fill, fillOpacity: layer==='zones'?0.12: layer==='forests'?0.08:0.28 };
  }
  function pointToLayer(feature:any, latlng:L.LatLng) {
    const layer = feature?.properties?.layer;
    const m = layerMeta[layer] || {color:'#666'};
    const obscured = feature?.properties?.obscured;
    return L.circleMarker(latlng, { radius: obscured?8:6, color:m.color, weight:2, fillColor:m.color, fillOpacity: obscured?0.15:0.75, dashArray: obscured?'4 3':undefined });
  }
  function onEach(feature:any, layer:L.Layer) {
    layer.on('click', ()=> setSelected(feature.properties));
    const p = feature.properties || {};
    layer.bindTooltip(`${p.name || p.layer || 'Feature'}${p.obscured?' (approx.)':''}`);
  }
  if (err) return <Page title="Forest map"><Err msg={err}/></Page>;
  if (!data) return <Page title="Forest map"><Loading/></Page>;
  return <Page title="Forest map" subtitle="Spatial view of regions, zones, observations, camera traps, change footprints, incidents, and restoration areas.">
    <div className="split">
      <div className="card panel">
        <h3>Layers</h3>
        <div style={{display:'grid',gap:10}}>
          {Object.keys(layerMeta).map(k => (
            <label key={k} style={{display:'flex',alignItems:'center',gap:10,fontWeight:500,margin:0}}>
              <input type="checkbox" checked={!!enabled[k]} onChange={e=>setEnabled({...enabled,[k]:e.target.checked})} style={{width:16,height:16}} />
              <span className="legend-dot" style={{background:layerMeta[k].color}}></span>{layerMeta[k].label}
            </label>
          ))}
        </div>
        <div style={{marginTop:18,borderTop:'1px solid var(--line)',paddingTop:14}}>
          <h3 style={{fontSize:18}}>Selected feature</h3>
          {!selected && <div className="muted">Click a feature on the map.</div>}
          {selected && <div style={{display:'grid',gap:8,fontSize:14}}>
            {Object.entries(selected).map(([k,v])=>(
              <div key={k} style={{display:'flex',justifyContent:'space-between',gap:12,borderBottom:'1px solid #edf1ed',paddingBottom:6}}>
                <span className="muted">{k}</span><span style={{textAlign:'right',fontWeight:500}}>{String(v)}</span>
              </div>
            ))}
          </div>}
        </div>
      </div>
      <div className="card panel" style={{padding:14}}>
        <div className="map-wrap">
          <MapContainer center={[12.55,75.15]} zoom={10} style={{height:'100%',width:'100%'}} scrollWheelZoom>
            <TileLayer attribution='&copy; OpenStreetMap contributors' url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
            {filtered && <GeoJSON key={JSON.stringify(enabled)} data={filtered as any} style={style as any} pointToLayer={pointToLayer as any} onEachFeature={onEach as any} />}
            <Fit data={filtered} />
          </MapContainer>
        </div>
        <div className="map-legend">
          {Object.entries(layerMeta).map(([k,m])=>(<span key={k}><span className="legend-dot" style={{background:m.color}}></span>{m.label}</span>))}
          <span><span className="legend-dot" style={{background:'#999',opacity:.35,border:'1px dashed #666'}}></span>obscured sensitive location</span>
        </div>
      </div>
    </div>
  </Page>;
}
