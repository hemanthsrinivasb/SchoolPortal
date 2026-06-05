import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import toast from 'react-hot-toast';
import axios from 'axios';
import { useAuthStore } from '../store/authStore';

export default function Login() {
  const [email, setEmail]       = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading]   = useState(false);
  const { setAuth }             = useAuthStore();
  const navigate                = useNavigate();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      const res = await axios.post('/api/v1/auth/login', { email, password });
      const { token, name, role } = res.data;
      setAuth(token, name, email, role);
      toast.success(`Welcome back, ${name}!`);
      navigate('/dashboard');
    } catch {
      toast.error('Invalid email or password');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen w-screen flex items-center justify-center bg-[#08090c] relative overflow-hidden px-4">
      {/* Dynamic background neon blobs */}
      <div className="absolute top-1/4 left-1/4 w-80 h-80 rounded-full bg-[#8b5cf6] filter blur-[100px] opacity-15 pointer-events-none animate-pulse" />
      <div className="absolute bottom-1/4 right-1/4 w-80 h-80 rounded-full bg-[#06b6d4] filter blur-[100px] opacity-15 pointer-events-none animate-pulse" style={{ animationDelay: '2s' }} />

      <div className="w-full max-w-md bg-[#11121a]/70 backdrop-blur-xl border border-white/10 rounded-2xl shadow-[0_0_50px_-12px_rgba(139,92,246,0.2)] overflow-hidden z-10">
        <div className="p-8">
          <div className="text-center mb-8">
            <h1 className="text-3xl font-extrabold tracking-tight bg-gradient-to-r from-[#8b5cf6] to-[#06b6d4] bg-clip-text text-transparent font-display">
              AI Campus Manager
            </h1>
            <p className="text-xs text-gray-400 mt-2">Next-Gen Academic Intelligence Hub</p>
          </div>

          <h2 className="text-lg font-semibold text-center text-white mb-6 font-display">Sign In</h2>

          <form onSubmit={handleSubmit} className="space-y-5">
            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-gray-400 uppercase tracking-wider">Email Address</label>
              <input
                type="email"
                className="w-full bg-white/5 border border-white/10 rounded-lg px-4 py-2.5 text-sm text-white placeholder-gray-500 focus:outline-none focus:border-[#8b5cf6]/50 focus:ring-1 focus:ring-[#8b5cf6]/30 transition-all"
                placeholder="you@domain.com"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
              />
            </div>

            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-gray-400 uppercase tracking-wider">Password</label>
              <input
                type="password"
                className="w-full bg-white/5 border border-white/10 rounded-lg px-4 py-2.5 text-sm text-white placeholder-gray-500 focus:outline-none focus:border-[#8b5cf6]/50 focus:ring-1 focus:ring-[#8b5cf6]/30 transition-all"
                placeholder="••••••••"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </div>

            <button
              type="submit"
              className="w-full mt-2 h-11 flex items-center justify-center bg-gradient-to-r from-[#8b5cf6] to-[#06b6d4] hover:from-[#7c3aed] hover:to-[#0891b2] text-white font-semibold text-sm rounded-lg border-0 disabled:opacity-50 cursor-pointer shadow-lg shadow-purple-500/10 hover:shadow-cyan-500/10 transition-all"
              disabled={loading}
            >
              {loading ? <span className="loading loading-spinner loading-sm" /> : 'Access Dashboard'}
            </button>
          </form>

          {/* Quick login demo helper */}
          <div className="mt-6 p-4 rounded-xl bg-white/5 border border-white/5 space-y-2">
            <p className="text-[11px] font-semibold text-gray-400 uppercase tracking-wider">Quick Demo Access</p>
            <div className="flex gap-2">
              <button 
                type="button" 
                onClick={() => { setEmail('admin@school.com'); setPassword('admin123'); }}
                className="flex-1 py-2 px-3 rounded-lg bg-[#8b5cf6]/10 hover:bg-[#8b5cf6]/20 border border-[#8b5cf6]/30 text-xs text-purple-300 font-medium transition-colors cursor-pointer text-center"
              >
                Prefill Admin Account
              </button>
            </div>
          </div>

          <p className="text-center text-xs text-gray-400 mt-6">
            Don't have an account yet?{' '}
            <Link to="/register" className="text-[#06b6d4] hover:underline font-semibold ml-0.5">
              Register
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
