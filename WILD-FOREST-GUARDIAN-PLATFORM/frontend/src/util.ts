export function fmtDate(v?:string){ if(!v) return '—'; const d=new Date(v); return isNaN(d.getTime())?v:d.toLocaleString(); }
export function fmtDateOnly(v?:string){ if(!v) return '—'; const d=new Date(v); return isNaN(d.getTime())?v:d.toLocaleDateString(); }
export function num(v:any, digits=1){ return v===null||v===undefined||v===''?'—':Number(v).toFixed(digits); }
export function toIsoLocal(dt:string){ return dt? new Date(dt).toISOString(): undefined; }
export function downloadBlob(blob:Blob, name:string){ const a=document.createElement('a'); a.href=URL.createObjectURL(blob); a.download=name; a.click(); URL.revokeObjectURL(a.href); }
