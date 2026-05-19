import { create } from 'zustand';
import { persist } from 'zustand/middleware';

interface AuthState {
  token: string | null;
  name: string | null;
  email: string | null;
  role: string | null;
  setAuth: (token: string, name: string, email: string, role: string) => void;
  logout: () => void;
  isLoggedIn: () => boolean;
  isAdmin: () => boolean;
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      token: null,
      name: null,
      email: null,
      role: null,
      setAuth: (token, name, email, role) => set({ token, name, email, role }),
      logout: () => set({ token: null, name: null, email: null, role: null }),
      isLoggedIn: () => !!get().token,
      isAdmin: () => get().role === 'ADMIN',
    }),
    { name: 'eazy-school-auth' }
  )
);
