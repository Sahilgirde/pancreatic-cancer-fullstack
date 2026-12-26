import React, { useEffect, useState } from 'react';
import { Pencil, Plus, Search, Trash2, X } from 'lucide-react';
import { api } from '../api/client';
import type { Patient } from '../types';

const emptyForm = {
  patientCode: '',
  fullName: '',
  age: 45,
  gender: 'Male',
  phone: '',
  email: '',
  medicalHistory: '',
};

export function PatientsPage() {
  const [patients, setPatients] = useState<Patient[]>([]);
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [form, setForm] = useState(emptyForm);

  const load = async () => {
    setLoading(true);
    try {
      setPatients(await api.getPatients(query));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load patients');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const openCreate = () => {
    setEditingId(null);
    setForm(emptyForm);
    setModalOpen(true);
  };

  const openEdit = (p: Patient) => {
    setEditingId(p.id);
    setForm({
      patientCode: p.patientCode,
      fullName: p.fullName,
      age: p.age,
      gender: p.gender,
      phone: p.phone || '',
      email: p.email || '',
      medicalHistory: p.medicalHistory || '',
    });
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    try {
      if (editingId) {
        await api.updatePatient(editingId, form);
      } else {
        await api.createPatient(form);
      }
      setModalOpen(false);
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save patient');
    }
  };

  const handleDelete = async (id: number) => {
    if (!confirm('Delete patient and all associated scan analyses?')) return;
    try {
      await api.deletePatient(id);
      setPatients((prev) => prev.filter((p) => p.id !== id));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to delete patient');
    }
  };

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.5rem' }}>
        <div>
          <h1 style={{ margin: 0, fontSize: '1.6rem' }}>Patient Directory</h1>
          <p style={{ margin: '0.25rem 0 0', color: '#64748b' }}>
            Manage patient records and clinical histories stored in MySQL.
          </p>
        </div>
        <button className="btn btn-primary" onClick={openCreate}>
          <Plus size={18} />
          Add Patient
        </button>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="card" style={{ marginBottom: '1.25rem', display: 'flex', gap: '0.5rem' }}>
        <input
          className="input"
          placeholder="Search patients by name, code, or email..."
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          onKeyDown={(e) => e.key === 'Enter' && load()}
        />
        <button className="btn btn-secondary" onClick={load}>
          <Search size={16} />
          Search
        </button>
      </div>

      <div className="card">
        {loading ? (
          <div>Loading patients...</div>
        ) : patients.length === 0 ? (
          <div style={{ color: '#64748b' }}>No patients found.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Full Name</th>
                  <th>Age / Gender</th>
                  <th>Contact</th>
                  <th>Medical History</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {patients.map((p) => (
                  <tr key={p.id}>
                    <td><strong>{p.patientCode}</strong></td>
                    <td>{p.fullName}</td>
                    <td>{p.age}y · {p.gender}</td>
                    <td style={{ fontSize: '0.84rem' }}>
                      <div>{p.phone || '—'}</div>
                      <div style={{ color: '#64748b' }}>{p.email || ''}</div>
                    </td>
                    <td style={{ maxWidth: '280px', fontSize: '0.85rem', color: '#475569' }}>
                      {p.medicalHistory || '—'}
                    </td>
                    <td>
                      <div style={{ display: 'flex', gap: '0.4rem' }}>
                        <button className="btn btn-secondary" style={{ padding: '0.35rem 0.6rem' }} onClick={() => openEdit(p)}>
                          <Pencil size={15} />
                        </button>
                        <button className="btn btn-danger" style={{ padding: '0.35rem 0.6rem' }} onClick={() => handleDelete(p.id)}>
                          <Trash2 size={15} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {modalOpen && (
        <div
          style={{
            position: 'fixed',
            inset: 0,
            background: 'rgba(15, 23, 42, 0.55)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: '1rem',
            zIndex: 50,
          }}
        >
          <div className="card" style={{ width: '100%', maxWidth: '500px' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
              <h2 style={{ margin: 0, fontSize: '1.2rem' }}>{editingId ? 'Edit Patient' : 'New Patient'}</h2>
              <button className="btn btn-secondary" style={{ padding: '0.35rem' }} onClick={() => setModalOpen(false)}>
                <X size={16} />
              </button>
            </div>
            <form onSubmit={handleSave} style={{ display: 'flex', flexDirection: 'column', gap: '0.85rem' }}>
              <div>
                <label className="field-label">Patient Code (auto-generated if blank)</label>
                <input
                  className="input"
                  value={form.patientCode}
                  onChange={(e) => setForm({ ...form, patientCode: e.target.value })}
                  placeholder="PT-2026-004"
                />
              </div>
              <div>
                <label className="field-label">Full Name</label>
                <input
                  className="input"
                  value={form.fullName}
                  onChange={(e) => setForm({ ...form, fullName: e.target.value })}
                  required
                />
              </div>
              <div className="grid-2">
                <div>
                  <label className="field-label">Age</label>
                  <input
                    className="input"
                    type="number"
                    min={0}
                    max={130}
                    value={form.age}
                    onChange={(e) => setForm({ ...form, age: Number(e.target.value) })}
                    required
                  />
                </div>
                <div>
                  <label className="field-label">Gender</label>
                  <select
                    className="select"
                    value={form.gender}
                    onChange={(e) => setForm({ ...form, gender: e.target.value })}
                  >
                    <option value="Male">Male</option>
                    <option value="Female">Female</option>
                    <option value="Other">Other</option>
                  </select>
                </div>
              </div>
              <div className="grid-2">
                <div>
                  <label className="field-label">Phone</label>
                  <input
                    className="input"
                    value={form.phone}
                    onChange={(e) => setForm({ ...form, phone: e.target.value })}
                  />
                </div>
                <div>
                  <label className="field-label">Email</label>
                  <input
                    className="input"
                    type="email"
                    value={form.email}
                    onChange={(e) => setForm({ ...form, email: e.target.value })}
                  />
                </div>
              </div>
              <div>
                <label className="field-label">Medical History</label>
                <textarea
                  className="textarea"
                  rows={3}
                  value={form.medicalHistory}
                  onChange={(e) => setForm({ ...form, medicalHistory: e.target.value })}
                />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '0.6rem', marginTop: '0.5rem' }}>
                <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  Save Patient
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

