import { useEffect, useState } from 'react';
import { Activity, AlertTriangle, CheckCircle2, Cpu, FileText, Users } from 'lucide-react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import type { DashboardSummary } from '../types';

export function DashboardPage() {
  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    api
      .getDashboard()
      .then(setSummary)
      .catch((e) => setError(e instanceof Error ? e.message : 'Failed to load dashboard'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="card">Loading clinical dashboard...</div>;
  if (error) return <div className="alert alert-error">{error}</div>;
  if (!summary) return null;

  const modelInfo = summary.aiModelInfo || {};

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.5rem' }}>
        <div>
          <h1 style={{ margin: 0, fontSize: '1.6rem' }}>Clinical Overview</h1>
          <p style={{ margin: '0.25rem 0 0', color: '#64748b' }}>
            Real-time diagnostic telemetry and patient screening metrics
          </p>
        </div>
        <Link to="/analyze" className="btn btn-primary">
          <Activity size={18} />
          New CT Scan Analysis
        </Link>
      </div>

      <div className="stats-grid">
        <div className="stat-card">
          <span className="stat-label">Total CT Scans</span>
          <span className="stat-value">{summary.totalScans}</span>
          <span style={{ fontSize: '0.82rem', color: '#64748b' }}>
            Avg Confidence: {summary.averageConfidence}%
          </span>
        </div>
        <div className="stat-card">
          <span className="stat-label">Registered Patients</span>
          <span className="stat-value" style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <Users size={22} color="#0f766e" />
            {summary.totalPatients}
          </span>
        </div>
        <div className="stat-card">
          <span className="stat-label">Tumor Detections</span>
          <span className="stat-value" style={{ color: '#dc2626' }}>{summary.tumorDetectedCount}</span>
          <span style={{ fontSize: '0.82rem', color: '#64748b' }}>
            High Risk: {summary.highRiskCount}
          </span>
        </div>
        <div className="stat-card">
          <span className="stat-label">Pending Review</span>
          <span className="stat-value" style={{ color: '#d97706' }}>{summary.pendingReviewCount}</span>
          <span style={{ fontSize: '0.82rem', color: '#64748b' }}>
            Normal Findings: {summary.normalTissueCount}
          </span>
        </div>
      </div>

      <div className="grid-2" style={{ marginBottom: '1.5rem' }}>
        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '1rem' }}>
            <h2 style={{ margin: 0, fontSize: '1.1rem', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <Cpu size={18} color="#0f766e" />
              Python AI Microservice Status
            </h2>
            <span className={`badge ${summary.aiServiceOnline ? 'badge-success' : 'badge-danger'}`}>
              {summary.aiServiceOnline ? <CheckCircle2 size={14} /> : <AlertTriangle size={14} />}
              {summary.aiServiceOnline ? 'ONLINE' : 'OFFLINE'}
            </span>
          </div>
          <div style={{ display: 'grid', gap: '0.5rem', fontSize: '0.9rem', color: '#334155' }}>
            <div><strong>Engine:</strong> {String(modelInfo.model_type || 'MedicalGradeHybridCNN')}</div>
            <div><strong>Checkpoint:</strong> {String(modelInfo.checkpoint || 'medical_grade_model.pth')}</div>
            <div>
              <strong>Quantum Layer (PennyLane):</strong>{' '}
              {modelInfo.quantum_available ? 'Active (4 Qubits, 3 Layers)' : 'Classical Fallback'}
            </div>
            <div><strong>Device:</strong> {String(modelInfo.device || 'cpu')}</div>
          </div>
        </div>

        <div className="card">
          <h2 style={{ margin: '0 0 1rem', fontSize: '1.1rem' }}>Diagnostic Distribution</h2>
          <div style={{ display: 'flex', flexDirection: 'column', gap: '0.85rem' }}>
            <div>
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.85rem', marginBottom: '0.3rem' }}>
                <span>Normal Tissue</span>
                <strong>{summary.normalTissueCount}</strong>
              </div>
              <div className="progress-track">
                <div
                  className="progress-fill"
                  style={{
                    width: `${summary.totalScans ? (summary.normalTissueCount / summary.totalScans) * 100 : 0}%`,
                    background: '#16a34a',
                  }}
                />
              </div>
            </div>
            <div>
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.85rem', marginBottom: '0.3rem' }}>
                <span>Pancreatic Tumor</span>
                <strong>{summary.tumorDetectedCount}</strong>
              </div>
              <div className="progress-track">
                <div
                  className="progress-fill"
                  style={{
                    width: `${summary.totalScans ? (summary.tumorDetectedCount / summary.totalScans) * 100 : 0}%`,
                    background: '#dc2626',
                  }}
                />
              </div>
            </div>
          </div>
        </div>
      </div>

      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
          <h2 style={{ margin: 0, fontSize: '1.1rem' }}>Recent Scan Analyses</h2>
          <Link to="/history" style={{ fontSize: '0.88rem', color: '#0f766e', fontWeight: 600 }}>
            View All Reports →
          </Link>
        </div>
        {summary.recentAnalyses.length === 0 ? (
          <p style={{ color: '#64748b' }}>No scans analyzed yet. Upload a CT scan to get started.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Patient</th>
                  <th>Prediction</th>
                  <th>Confidence</th>
                  <th>Risk</th>
                  <th>Review</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {summary.recentAnalyses.map((item) => (
                  <tr key={item.id}>
                    <td>
                      <div style={{ fontWeight: 600 }}>{item.patientName}</div>
                      <div style={{ fontSize: '0.78rem', color: '#64748b' }}>{item.patientCode}</div>
                    </td>
                    <td>
                      <span
                        className={`badge ${
                          item.prediction.toLowerCase().includes('tumor') ? 'badge-danger' : 'badge-success'
                        }`}
                      >
                        {item.prediction}
                      </span>
                    </td>
                    <td>{item.confidence.toFixed(1)}% ({item.confidenceLevel})</td>
                    <td>
                      <span
                        className={`badge ${
                          item.riskLevel === 'HIGH'
                            ? 'badge-danger'
                            : item.riskLevel === 'MODERATE'
                            ? 'badge-warning'
                            : 'badge-success'
                        }`}
                      >
                        {item.riskLevel}
                      </span>
                    </td>
                    <td>{item.reviewStatus}</td>
                    <td>
                      <Link to={`/reports/${item.id}`} className="btn btn-secondary" style={{ padding: '0.35rem 0.7rem' }}>
                        <FileText size={14} />
                        Open
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

