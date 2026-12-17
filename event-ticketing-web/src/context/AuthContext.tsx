import { createContext, useCallback, useContext, useState, type ReactNode } from 'react';
import { authService } from '../services/authService';
import { tokenStore } from '../services/http/tokenStore';
import { normalizeApiError } from '../services/http/errorNormalizer';
import type { AuthSession } from '../types/auth';
import type { NormalizedApiError } from '../types/apiError';

interface AuthContextValue {
  session: AuthSession | null;
  isAuthenticated: boolean;
  isAuthModalOpen: boolean;
  isIssuingToken: boolean;
  authError: NormalizedApiError | null;
  openAuthModal: () => void;
  closeAuthModal: () => void;
  loginWithDevToken: (userId: string, role?: string) => Promise<boolean>;
  setManualToken: (rawToken: string) => void;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<AuthSession | null>(() => tokenStore.getSession());
  const [isAuthModalOpen, setIsAuthModalOpen] = useState(false);
  const [isIssuingToken, setIsIssuingToken] = useState(false);
  const [authError, setAuthError] = useState<NormalizedApiError | null>(null);

  const openAuthModal = useCallback(() => {
    setAuthError(null);
    setIsAuthModalOpen(true);
  }, []);

  const closeAuthModal = useCallback(() => {
    setIsAuthModalOpen(false);
  }, []);

  const loginWithDevToken = useCallback(async (userId: string, role = 'USER'): Promise<boolean> => {
    setIsIssuingToken(true);
    setAuthError(null);
    try {
      const res = await authService.issueDevToken({ userId: userId.trim(), role });
      const nextSession: AuthSession = {
        accessToken: res.accessToken,
        userId: res.userId,
        role: res.role,
      };
      tokenStore.setSession(nextSession);
      setSession(nextSession);
      setIsAuthModalOpen(false);
      return true;
    } catch (err) {
      setAuthError(normalizeApiError(err));
      return false;
    } finally {
      setIsIssuingToken(false);
    }
  }, []);

  const setManualToken = useCallback((rawToken: string) => {
    const nextSession = tokenStore.setRawToken(rawToken);
    setSession(nextSession);
    setAuthError(null);
    setIsAuthModalOpen(false);
  }, []);

  const logout = useCallback(() => {
    tokenStore.clear();
    setSession(null);
  }, []);

  return (
    <AuthContext
      value={{
        session,
        isAuthenticated: session !== null,
        isAuthModalOpen,
        isIssuingToken,
        authError,
        openAuthModal,
        closeAuthModal,
        loginWithDevToken,
        setManualToken,
        logout,
      }}
    >
      {children}
    </AuthContext>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside <AuthProvider>');
  }
  return ctx;
}
