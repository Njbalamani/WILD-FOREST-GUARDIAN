const KEY = 'wfg_token';
const USER = 'wfg_user';

export function getToken() { return localStorage.getItem(KEY); }
export function setAuth(token: string, user: any) { localStorage.setItem(KEY, token); localStorage.setItem(USER, JSON.stringify(user)); }
export function clearAuth() { localStorage.removeItem(KEY); localStorage.removeItem(USER); }
export function getStoredUser() { try { const v = localStorage.getItem(USER); return v ? JSON.parse(v) : null; } catch { return null; } }

export class ApiError extends Error { status: number; body: any; constructor(status:number, message:string, body:any){ super(message); this.status=status; this.body=body; } }

async function request(path: string, options: RequestInit = {}) {
  const token = getToken();
  const headers = new Headers(options.headers || {});
  if (token) headers.set('Authorization', `Bearer ${token}`);
  const isForm = options.body instanceof FormData;
  if (!isForm && options.body && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json');
  const res = await fetch(path, { ...options, headers });
  if (res.status === 401) { clearAuth(); }
  const text = await res.text();
  let data: any = null;
  try { data = text ? JSON.parse(text) : null; } catch { data = text; }
  if (!res.ok) {
    const msg = (data && (data.message || data.error)) || `Request failed (${res.status})`;
    throw new ApiError(res.status, msg, data);
  }
  return data;
}

export const api = {
  get: (p:string) => request(p),
  post: (p:string, body?:any) => request(p, { method:'POST', body: body instanceof FormData ? body : JSON.stringify(body) }),
  put: (p:string, body?:any) => request(p, { method:'PUT', body: JSON.stringify(body) }),
  del: (p:string) => request(p, { method:'DELETE' }),
  upload: (p:string, form:FormData) => request(p, { method:'POST', body: form }),
  blobUrl: async (p:string) => {
    const token = getToken();
    const res = await fetch(p, { headers: token ? { Authorization: `Bearer ${token}` } : {} });
    if (!res.ok) throw new Error('Failed to load file');
    const blob = await res.blob();
    return URL.createObjectURL(blob);
  }
};
