import React, { useEffect, useState } from 'react';
import { ArrowLeft, CheckCircle2, Download } from 'lucide-react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api/client';
import type { ScanAnalysis } from '../types';

export function ReportDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [report, setReport] = useState<ScanAnalysis | null>(null);
  const [reviewStatus, setReviewStatus] = useState('PENDING_REVIEW');
  const [doctorNotes, setDoctorNotes] = useState('');
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    if (!id) return;
    api
      .getAnalysis(Number(id))
      .then((data) => {
        setReport(data);
        setReviewStatus(data.reviewStatus);
        setDoctorNotes(data.doctorNotes || '');
      })
      .catch((err) => setError(err instanceof Error ? err.message : 'Failed to load report'));
  }, [id]);

  const handleSaveReview = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!report) return;
    setSaving(true);
    setMessage('');
    setError('');
    try {
      const updated = await api.updateReview(report.id, reviewStatus, doctorNotes);
      setReport(updated);
      setMessage('Clinical review updated successfully.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to update review');
    } finally {
      setSaving(false);
    }
  };

  if (error && !report) return <div className="alert alert-error">{error}</div>;
  if (!report) return <div className="card">Loading diagnostic report...</div>;

  const isTumor = report.prediction.toLowerCase().includes('tumor');

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.25rem' }}>
        <Link to="/history" className="btn btn-secondary">
          <ArrowLeft size={16} />
          Back to History
        </Link>
        <button className="btn btn-primary" onClick={() => api.downloadPdfReport(report.id)}>
          <Download size={16} />
          Download Official PDF Report
        </button>
      </div>

      {message && <div className="alert alert-success">{message}</div>}
      {error && <div className="alert alert-error">{error}</div>}

      <div className="grid-2">
        <div className="card">
          <h2 style={{ margin: '0 0 1rem', fontSize: '1.15rem' }}>CT Scan Image & Patient Profile</h2>
          <div style={{ background: '#0f172a', borderRadius: '10px', padding: '1rem', textAlign: 'center', marginBottom: '1rem' }}>
            <img
              src={report.imageUrl}
              alt={report.originalFilename}
              style={{ maxWidth: '100%', maxHeight: '300px', borderRadius: '6px' }}
            />
          </div>
          <div style={{ display: 'grid', gap: '0.45rem', fontSize: '0.9rem' }}>
            <div><strong>Patient:</strong> {report.patientName} ({report.patientCode})</div>
            <div><strong>Age / Gender:</strong> {report.patientAge} yrs · {report.patientGender}</div>
            <div><strong>Original File:</strong> {report.originalFilename}</div>
            <div><strong>Analyzed At:</strong> {new Date(report.analyzedAt).toLocaleString()}</div>
            <div><strong>Engine:</strong> {report.modelType || 'MedicalGradeHybridCNN'}</div>
          </div>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
          <div className="card">
            <h2 style={{ margin: '0 0 0.85rem', fontSize: '1.15rem' }}>AI Diagnostic Findings</h2>
            <div style={{ marginBottom: '1rem' }}>
              <span className={`badge ${isTumor ? 'badge-danger' : 'badge-success'}`} style={{ fontSize: '0.95rem', padding: '0.4rem 0.9rem' }}>
                {report.prediction}
              </span>
              <span className="badge badge-neutral" style={{ marginLeft: '0.5rem' }}>
                Risk: {report.riskLevel}
              </span>
            </div>

            <div style={{ display: 'grid', gap: '0.5rem', fontSize: '0.9rem', marginBottom: '1rem' }}>
              <div><strong>Confidence:</strong> {report.confidence.toFixed(2)}% ({report.confidenceLevel})</div>
              <div><strong>Tumor Probability:</strong> {report.tumorProbability.toFixed(2)}%</div>
              <div><strong>Normal Probability:</strong> {report.normalProbability.toFixed(2)}%</div>
              <div><strong>Uncertainty Margin:</strong> ±{report.uncertainty.toFixed(2)}%</div>
            </div>

            <div style={{ fontWeight: 700, fontSize: '0.9rem', marginBottom: '0.4rem' }}>Recommendations</div>
            <ul style={{ margin: 0, paddingLeft: '1.2rem', fontSize: '0.88rem', color: '#334155', lineHeight: 1.55 }}>
              {report.recommendations.map((rec, i) => (
                <li key={i}>{rec}</li>
              ))}
            </ul>
          </div>

          <form onSubmit={handleSaveReview} className="card" style={{ display: 'flex', flexDirection: 'column', gap: '0.9rem' }}>
            <h2 style={{ margin: 0, fontSize: '1.1rem' }}>Radiologist Review & Sign-Off</h2>
            <div>
              <label className="field-label">Review Decision</label>
              <select className="select" value={reviewStatus} onChange={(e) => setReviewStatus(e.target.value)}>
                <option value="PENDING_REVIEW">PENDING_REVIEW</option>
                <option value="AUTO_CLEARED">AUTO_CLEARED</option>
                <option value="CONFIRMED">CONFIRMED (Agree with AI)</option>
                <option value="OVERRIDDEN">OVERRIDDEN (Clinical Override)</option>
              </select>
            </div>
            <div>
              <label className="field-label">Physician Clinical Notes</label>
              <textarea
                className="textarea"
                rows={4}
                value={doctorNotes}
                onChange={(e) => setDoctorNotes(e.target.value)}
                placeholder="Enter radiological findings, follow-up plan, or tumor board notes..."
              />
            </div>
            <button type="submit" className="btn btn-primary" disabled={saving}>
              <CheckCircle2 size={16} />
              {saving ? 'Saving Review...' : 'Save Clinical Review'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}

