import { createContext, useContext, useEffect, useMemo, useState } from "react";
import { loginWithBasicAuth } from "../api/authApi";
import { setAuthStateGetter } from "../api/httpClient";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [authUser, setAuthUser] = useState(null);
  const [isAuthLoading, setIsAuthLoading] = useState(false);

  useEffect(() => {
    setAuthStateGetter(() => authUser);
  }, [authUser]);

  const login = async (username, password) => {
    setIsAuthLoading(true);
    try {
      const authenticatedUser = await loginWithBasicAuth(username, password);
      setAuthUser(authenticatedUser);
      return authenticatedUser;
    } finally {
      setIsAuthLoading(false);
    }
  };

  const logout = () => {
    setAuthUser(null);
  };

  const value = useMemo(
    () => ({
      authUser,
      isAuthenticated: Boolean(authUser),
      isAuthLoading,
      login,
      logout
    }),
    [authUser, isAuthLoading]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used inside AuthProvider");
  }
  return context;
}
