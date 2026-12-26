import React, { useState } from 'react';
import { Microscope, ShieldCheck } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function LoginPage() {
  const { login, register } = useAuth();
  const navigate = useNavigate();

  const [isRegister, setIsRegister] = useState(false);
  const [username, setUsername] = useState('dr.sharma');
  const [password, setPassword] = useState('Doctor@123');
  const [email, setEmail] = useState('');
  const [fullName, setFullName] = useState('');
  const [specialization, setSpecialization] = useState('Radiology & Oncology');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      if (isRegister) {
        await register({ username, email, password, fullName, specialization });
      } else {
        await login(username, password);
      }
      navigate('/');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Authentication failed');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      style={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        background: 'linear-gradient(135deg, #0f172a 0%, #134e4a 100%)',
        padding: '1.5rem',
      }}
    >
      <div className="card" style={{ width: '100%', maxWidth: '440px', padding: '2rem' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', marginBottom: '1.25rem' }}>
          <div className="sidebar-brand-icon">
            <Microscope size={22} />
          </div>
          <div>
            <h1 style={{ margin: 0, fontSize: '1.35rem' }}>PancreaAI Clinical Portal</h1>
            <div style={{ fontSize: '0.82rem', color: '#64748b' }}>
              Quantum-Enhanced Pancreatic Cancer Detection
            </div>
          </div>
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
          <div>
            <label className="field-label">Username</label>
            <input
              className="input"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              required
              placeholder="dr.sharma"
            />
          </div>

          {isRegister && (
            <>
              <div>
                <label className="field-label">Full Name</label>
                <input
                  className="input"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  required
                  placeholder="Dr. Priya Patel"
                />
              </div>
              <div>
                <label className="field-label">Email</label>
                <input
                  className="input"
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                  placeholder="doctor@hospital.org"
                />
              </div>
              <div>
                <label className="field-label">Specialization</label>
                <input
                  className="input"
                  value={specialization}
                  onChange={(e) => setSpecialization(e.target.value)}
                  placeholder="Radiology & Oncology"
                />
              </div>
            </>
          )}

          <div>
            <label className="field-label">Password</label>
            <input
              className="input"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              placeholder="••••••••"
            />
          </div>

          <button type="submit" className="btn btn-primary" disabled={submitting} style={{ width: '100%' }}>
            <ShieldCheck size={18} />
            {submitting ? 'Authenticating...' : isRegister ? 'Create Doctor Account' : 'Sign In'}
          </button>
        </form>

        {!isRegister && (
          <div
            style={{
              marginTop: '1rem',
              padding: '0.75rem',
              background: '#f8fafc',
              borderRadius: '8px',
              border: '1px solid #e2e8f0',
              fontSize: '0.8rem',
              color: '#475569',
            }}
          >
            <div><strong>Demo Doctor:</strong> dr.sharma / Doctor@123</div>
            <div><strong>Demo Admin:</strong> admin / Admin@123</div>
          </div>
        )}

        <div style={{ marginTop: '1rem', textAlign: 'center', fontSize: '0.88rem' }}>
          <button
            type="button"
            onClick={() => {
              setIsRegister(!isRegister);
              setError('');
            }}
            style={{
              background: 'none',
              border: 'none',
              color: '#0f766e',
              fontWeight: 600,
              cursor: 'pointer',
            }}
          >
            {isRegister ? 'Already registered? Sign In' : 'New Clinician? Register Account'}
          </button>
        </div>
      </div>
    </div>
  );
}

