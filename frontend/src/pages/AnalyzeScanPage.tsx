import React, { useEffect, useState } from 'react';
import { Brain, Download, FileCheck2, UploadCloud } from 'lucide-react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import type { Patient, ScanAnalysis } from '../types';

export function AnalyzeScanPage() {
  const [patients, setPatients] = useState<Patient[]>([]);
  const [selectedPatientId, setSelectedPatientId] = useState<number | ''>('');
  const [file, setFile] = useState<File | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string>('');
  const [skipValidation, setSkipValidation] = useState(false);
  const [doctorNotes, setDoctorNotes] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [result, setResult] = useState<ScanAnalysis | null>(null);

  useEffect(() => {
    api.getPatients().then((list) => {
      setPatients(list);
      if (list.length > 0) setSelectedPatientId(list[0].id);
    });
  }, []);

  const handleFileSelect = (chosen: File | null) => {
    setFile(chosen);
    setResult(null);
    setError('');
    if (previewUrl) URL.revokeObjectURL(previewUrl);
    if (chosen) {
      setPreviewUrl(URL.createObjectURL(chosen));
    } else {
      setPreviewUrl('');
    }
  };

  const handleAnalyze = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedPatientId) {
      setError('Please select a patient first.');
      return;
    }
    if (!file) {
      setError('Please select a CT scan image.');
      return;
    }
    setError('');
    setLoading(true);
    try {
      const res = await api.analyzeScan(Number(selectedPatientId), file, skipValidation, doctorNotes);
      setResult(res);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Analysis failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div>
      <h1 style={{ margin: '0 0 0.25rem', fontSize: '1.6rem' }}>CT Scan AI Analysis</h1>
      <p style={{ margin: '0 0 1.5rem', color: '#64748b' }}>
        Upload an axial abdominal CT scan for ResNet18 + Quantum-Layer screening and clinical reporting.
      </p>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="grid-2">
        <form onSubmit={handleAnalyze} className="card" style={{ display: 'flex', flexDirection: 'column', gap: '1.1rem' }}>
          <div>
            <label className="field-label">Select Patient</label>
            <select
              className="select"
              value={selectedPatientId}
              onChange={(e) => setSelectedPatientId(e.target.value ? Number(e.target.value) : '')}
              required
            >
              <option value="">-- Choose Patient --</option>
              {patients.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.fullName} ({p.patientCode}, {p.age}y {p.gender})
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="field-label">CT Scan Image (PNG, JPG, BMP)</label>
            <label
              style={{
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'center',
                padding: '1.75rem',
                border: '2px dashed #cbd5e1',
                borderRadius: '12px',
                background: '#f8fafc',
                cursor: 'pointer',
                textAlign: 'center',
              }}
            >
              <UploadCloud size={32} color="#0f766e" />
              <div style={{ fontWeight: 600, marginTop: '0.5rem' }}>
                {file ? file.name : 'Click to browse CT scan image'}
              </div>
              <div style={{ fontSize: '0.8rem', color: '#64748b', marginTop: '0.25rem' }}>
                Minimum 128×128 grayscale CT slice recommended
              </div>
              <input
                type="file"
                accept="image/*"
                style={{ display: 'none' }}
                onChange={(e) => handleFileSelect(e.target.files?.[0] || null)}
              />
            </label>
          </div>

          {previewUrl && (
            <div style={{ textAlign: 'center', background: '#0f172a', borderRadius: '10px', padding: '0.75rem' }}>
              <img
                src={previewUrl}
                alt="CT Scan Preview"
                style={{ maxHeight: '220px', maxWidth: '100%', borderRadius: '6px' }}
              />
            </div>
          )}

          <div>
            <label className="field-label">Clinical Notes (Optional)</label>
            <textarea
              className="textarea"
              rows={3}
              value={doctorNotes}
              onChange={(e) => setDoctorNotes(e.target.value)}
              placeholder="Patient symptoms, contrast phase, or referral notes..."
            />
          </div>

          <label style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', fontSize: '0.86rem', color: '#475569' }}>
            <input
              type="checkbox"
              checked={skipValidation}
              onChange={(e) => setSkipValidation(e.target.checked)}
            />
            Bypass strict grayscale CT pre-validation (advanced testing only)
          </label>

          <button type="submit" className="btn btn-primary" disabled={loading}>
            <Brain size={18} />
            {loading ? 'Running Quantum-CNN Inference...' : 'Analyze CT Scan'}
          </button>
        </form>

        <div className="card">
          <h2 style={{ margin: '0 0 1rem', fontSize: '1.15rem' }}>Diagnostic Output</h2>
          {!result ? (
            <div style={{ color: '#64748b', padding: '2rem 0', textAlign: 'center' }}>
              Submit a CT scan on the left to view AI prediction probabilities, risk classification, and clinical guidance.
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '1.1rem' }}>
              <div
                style={{
                  padding: '1rem',
                  borderRadius: '10px',
                  background: result.prediction.toLowerCase().includes('tumor') ? '#fef2f2' : '#f0fdf4',
                  border: `1px solid ${result.prediction.toLowerCase().includes('tumor') ? '#fecaca' : '#bbf7d0'}`,
                }}
              >
                <div style={{ fontSize: '0.8rem', fontWeight: 700, color: '#64748b' }}>PRIMARY PREDICTION</div>
                <div
                  style={{
                    fontSize: '1.45rem',
                    fontWeight: 800,
                    color: result.prediction.toLowerCase().includes('tumor') ? '#b91c1c' : '#15803d',
                  }}
                >
                  {result.prediction}
                </div>
                <div style={{ fontSize: '0.9rem', marginTop: '0.35rem' }}>
                  Confidence: <strong>{result.confidence.toFixed(2)}%</strong> ({result.confidenceLevel}) · Risk:{' '}
                  <strong>{result.riskLevel}</strong>
                </div>
              </div>

              <div>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.85rem', marginBottom: '0.3rem' }}>
                  <span>Normal Tissue Probability</span>
                  <strong>{result.normalProbability.toFixed(2)}%</strong>
                </div>
                <div className="progress-track">
                  <div className="progress-fill" style={{ width: `${result.normalProbability}%`, background: '#16a34a' }} />
                </div>
              </div>

              <div>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.85rem', marginBottom: '0.3rem' }}>
                  <span>Pancreatic Tumor Probability</span>
                  <strong>{result.tumorProbability.toFixed(2)}%</strong>
                </div>
                <div className="progress-track">
                  <div className="progress-fill" style={{ width: `${result.tumorProbability}%`, background: '#dc2626' }} />
                </div>
              </div>

              <div>
                <div style={{ fontWeight: 700, fontSize: '0.9rem', marginBottom: '0.5rem' }}>
                  Clinical Recommendations
                </div>
                <ul style={{ margin: 0, paddingLeft: '1.25rem', color: '#334155', fontSize: '0.88rem', lineHeight: 1.6 }}>
                  {result.recommendations.map((rec, idx) => (
                    <li key={idx}>{rec}</li>
                  ))}
                </ul>
              </div>

              <div style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
                <button
                  type="button"
                  className="btn btn-primary"
                  onClick={() => api.downloadPdfReport(result.id)}
                >
                  <Download size={16} />
                  Download PDF Report
                </button>
                <Link to={`/reports/${result.id}`} className="btn btn-secondary">
                  <FileCheck2 size={16} />
                  Full Report & Review
                </Link>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

