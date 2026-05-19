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

  const field = (key: keyof typeof form, label: string, type = 'text') => (
    <div className="form-control">
      <label className="label"><span className="label-text">{label}</span></label>
      <input type={type} className="input input-bordered" required={key !== 'mobileNumber'}
        value={form[key]} onChange={(e) => setForm({ ...form, [key]: e.target.value })} />
    </div>
  );

  return (
    <div className="min-h-screen flex items-center justify-center bg-base-200">
      <div className="card w-full max-w-md bg-base-100 shadow-xl">
        <div className="card-body">
          <h1 className="text-2xl font-bold text-center text-primary mb-2">EazySchool</h1>
          <h2 className="card-title justify-center mb-4">Create Account</h2>
          <form onSubmit={handleSubmit} className="space-y-3">
            {field('name', 'Full Name')}
            {field('email', 'Email', 'email')}
            {field('password', 'Password', 'password')}
            {field('mobileNumber', 'Mobile Number (optional)', 'tel')}
            <button type="submit" className="btn btn-primary w-full mt-2" disabled={loading}>
              {loading ? <span className="loading loading-spinner" /> : 'Register'}
            </button>
          </form>
          <p className="text-center text-sm mt-4">
            Already have an account?{' '}
            <Link to="/login" className="link link-primary">Sign in</Link>
          </p>
        </div>
      </div>
    </div>
  );
}
