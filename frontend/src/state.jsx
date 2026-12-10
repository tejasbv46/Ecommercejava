import { createContext, useContext, useEffect, useMemo, useState } from 'react';
import api from './api';

const AuthContext = createContext(null);
export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => { try { return JSON.parse(localStorage.getItem('ct_user')); } catch { return null; } });
  const [cartCount, setCartCount] = useState(0);
  const [busy, setBusy] = useState(false);
  const signIn = async (credentials, endpoint = 'login') => {
    setBusy(true);
    try {
      const { data } = await api.post(`/auth/${endpoint}`, credentials);
      localStorage.setItem('ct_token', data.token);
      localStorage.setItem('ct_user', JSON.stringify(data.user));
      setUser(data.user);
      return data.user;
    } finally { setBusy(false); }
  };
  const signOut = () => { localStorage.removeItem('ct_token'); localStorage.removeItem('ct_user'); setUser(null); setCartCount(0); };
  const refreshCart = async () => {
    if (!localStorage.getItem('ct_token')) { setCartCount(0); return; }
    try { const { data } = await api.get('/cart'); setCartCount(data.items.reduce((n, item) => n + item.quantity, 0)); } catch { setCartCount(0); }
  };
  useEffect(() => {
    const clearExpired = () => { setUser(null); setCartCount(0); };
    window.addEventListener('ct:unauthorized', clearExpired);
    if (localStorage.getItem('ct_token')) api.get('/profile').then(({data}) => { setUser(data); localStorage.setItem('ct_user', JSON.stringify(data)); }).catch(() => clearExpired());
    return () => window.removeEventListener('ct:unauthorized', clearExpired);
  }, []);
  useEffect(() => { refreshCart(); }, [user?.id]);
  const value = useMemo(() => ({ user, signIn, signOut, cartCount, refreshCart, busy }), [user, cartCount, busy]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
export const useAuth = () => useContext(AuthContext);
