import { createContext, useContext, useEffect, useState } from 'react';
import { api, clearAuth, getStoredUser, getToken, setAuth } from './api';
import type { User } from './types';

type AuthCtx = { user: User|null; login: (u:string,p:string)=>Promise<void>; logout: ()=>void; refresh: ()=>Promise<void>; has:(perm:string)=>boolean; role:(...r:string[])=>boolean; };
const Ctx = createContext<AuthCtx>(null as any);

export function AuthProvider({children}:{children:React.ReactNode}) {
  const [user, setUser] = useState<User|null>(getStoredUser());
  useEffect(() => { if (getToken() && !user) { api.get('/api/auth/me').then((u)=>{ setUser(u); localStorage.setItem('wfg_user', JSON.stringify(u)); }).catch(()=>{ clearAuth(); setUser(null); }); } }, []);
  async function login(username:string, password:string) {
    const res = await api.post('/api/auth/login', {username, password});
    setAuth(res.token, res.user);
    setUser(res.user);
  }
  function logout() { clearAuth(); setUser(null); }
  async function refresh() { const u = await api.get('/api/auth/me'); setUser(u); localStorage.setItem('wfg_user', JSON.stringify(u)); }
  const has = (perm:string) => !!user?.permissions?.includes(perm);
  const role = (...r:string[]) => !!user && r.includes(user.role);
  return <Ctx.Provider value={{user, login, logout, refresh, has, role}}>{children}</Ctx.Provider>;
}
export function useAuth(){ return useContext(Ctx); }
