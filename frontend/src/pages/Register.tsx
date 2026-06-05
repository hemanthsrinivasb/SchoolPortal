import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import toast from 'react-hot-toast';
import axios from 'axios';
import { useAuthStore } from '../store/authStore';

export default function Register() {
  const [form, setForm]   = useState({ name: '', email: '', password: '', mobileNumber: '' });
  const [loading, setLoading] = useState(false);
  const { setAuth }           = useAuthStore();
  const navigate              = useNavigate();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      const res = await axios.post('/api/v1/auth/register', form);
      const { token, name, role } = res.data;
      setAuth(token, name, form.email, role);
      toast.success('Account created!');
      navigate('/dashboard');
    } catch {
      toast.error('Registration failed — email may already be in use');
    } finally {
      setLoading(false);
    }
  };

  const field = (key: keyof typeof form, label: string, placeholder: string, type = 'text') => (
    <div className="space-y-1.5">
      <label className="text-xs font-semibold text-gray-400 uppercase tracking-wider">{label}</label>
      <input
        type={type}
        className="w-full bg-white/5 border border-white/10 rounded-lg px-4 py-2.5 text-sm text-white placeholder-gray-500 focus:outline-none focus:border-[#8b5cf6]/50 focus:ring-1 focus:ring-[#8b5cf6]/30 transition-all"
        placeholder={placeholder}
        required={key !== 'mobileNumber'}
        value={form[key]}
        onChange={(e) => setForm({ ...form, [key]: e.target.value })}
      />
    </div>
  );

  return (
    <div className="min-h-screen w-screen flex items-center justify-center bg-[#08090c] relative overflow-hidden px-4 py-8">
      {/* Dynamic background neon blobs */}
      <div className="absolute top-1/4 left-1/4 w-80 h-80 rounded-full bg-[#8b5cf6] filter blur-[100px] opacity-15 pointer-events-none animate-pulse" />
      <div className="absolute bottom-1/4 right-1/4 w-80 h-80 rounded-full bg-[#06b6d4] filter blur-[100px] opacity-15 pointer-events-none animate-pulse" style={{ animationDelay: '2s' }} />

      <div className="w-full max-w-md bg-[#11121a]/70 backdrop-blur-xl border border-white/10 rounded-2xl shadow-[0_0_50px_-12px_rgba(139,92,246,0.2)] overflow-hidden z-10">
        <div className="p-8">
          <div className="text-center mb-6">
            <h1 className="text-3xl font-extrabold tracking-tight bg-gradient-to-r from-[#8b5cf6] to-[#06b6d4] bg-clip-text text-transparent font-display">
              AI Campus Manager
            </h1>
            <p className="text-xs text-gray-400 mt-2">Next-Gen Academic Intelligence Hub</p>
          </div>

          <h2 className="text-lg font-semibold text-center text-white mb-6 font-display">Create Account</h2>

          <form onSubmit={handleSubmit} className="space-y-4">
            {field('name', 'Full Name', 'John Doe')}
            {field('email', 'Email Address', 'you@domain.com', 'email')}
            {field('password', 'Password', '••••••••', 'password')}
            {field('mobileNumber', 'Mobile Number (optional)', 'e.g. 9999999999', 'tel')}

            <button
              type="submit"
              className="w-full mt-4 h-11 flex items-center justify-center bg-gradient-to-r from-[#8b5cf6] to-[#06b6d4] hover:from-[#7c3aed] hover:to-[#0891b2] text-white font-semibold text-sm rounded-lg border-0 disabled:opacity-50 cursor-pointer shadow-lg shadow-purple-500/10 hover:shadow-cyan-500/10 transition-all"
              disabled={loading}
            >
              {loading ? <span className="loading loading-spinner loading-sm" /> : 'Register Account'}
            </button>
          </form>

          <p className="text-center text-xs text-gray-400 mt-6">
            Already have an account?{' '}
            <Link to="/login" className="text-[#06b6d4] hover:underline font-semibold ml-0.5">
              Sign in
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
