import { createContext, useContext, useState, useCallback, useEffect } from 'react';
import { getStoredAuth, setStoredAuth, clearStoredAuth } from '../services/api';
import { authService } from '../services/authService';
import { partnerService } from '../services/partnerService';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(() => getStoredAuth());
  const [loadingProfile, setLoadingProfile] = useState(false);

  const user = auth?.user || null;
  const isAuthenticated = Boolean(auth?.accessToken);

  const persistSession = useCallback((authResponse, rememberMe = true) => {
    setStoredAuth(authResponse, rememberMe);
    setAuth(authResponse);
  }, []);

  const login = useCallback(async (credentials) => {
    const data = await authService.login(credentials);
    persistSession(data, credentials.rememberMe);
    return data;
  }, [persistSession]);

  const register = useCallback(async (payload) => {
    const data = await authService.register(payload);
    persistSession(data, true);
    return data;
  }, [persistSession]);

  const logout = useCallback(() => {
    clearStoredAuth();
    setAuth(null);
  }, []);

  const refreshProfile = useCallback(async () => {
    if (!getStoredAuth()?.accessToken) return null;
    setLoadingProfile(true);
    try {
      const profile = await partnerService.getProfile();
      setAuth((prev) => {
        if (!prev) return prev;
        const updated = { ...prev, user: profile };
        const remember = Boolean(localStorage.getItem('deliverylog_auth'));
        setStoredAuth(updated, remember);
        return updated;
      });
      return profile;
    } catch {
      return null;
    } finally {
      setLoadingProfile(false);
    }
  }, []);

  const updateLocalUser = useCallback((profile) => {
    setAuth((prev) => {
      if (!prev) return prev;
      const updated = { ...prev, user: profile };
      const remember = Boolean(localStorage.getItem('deliverylog_auth'));
      setStoredAuth(updated, remember);
      return updated;
    });
  }, []);

  useEffect(() => {
    if (isAuthenticated && !auth?.user) {
      refreshProfile();
    }
  }, [isAuthenticated, auth?.user, refreshProfile]);

  return (
    <AuthContext.Provider
      value={{
        auth,
        user,
        isAuthenticated,
        loadingProfile,
        login,
        register,
        logout,
        refreshProfile,
        updateLocalUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}
