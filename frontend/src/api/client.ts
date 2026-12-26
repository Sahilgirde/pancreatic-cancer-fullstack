import type { AuthResponse, DashboardSummary, Patient, ScanAnalysis, UserInfo } from '../types';

const TOKEN_KEY = 'pancreatic_ai_token';

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getToken();
  const headers = new Headers(options.headers || {});
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  if (!(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  const res = await fetch(path, { ...options, headers });
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const errBody = await res.json();
      if (errBody.error) {
        message = errBody.error;
      }
      if (errBody.fieldErrors) {
        const details = Object.entries(errBody.fieldErrors)
          .map(([k, v]) => `${k}: ${v}`)
          .join(', ');
        message = `${message} (${details})`;
      }
    } catch {
      // ignore non-json error
    }
    throw new Error(message);
  }
  if (res.status === 204) {
    return undefined as T;
  }
  return res.json() as Promise<T>;
}

export const api = {
  login: (username: string, password: string) =>
    request<AuthResponse>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    }),

  register: (payload: {
    username: string;
    email: string;
    password: string;
    fullName: string;
    specialization?: string;
  }) =>
    request<AuthResponse>('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  me: () => request<UserInfo>('/api/auth/me'),

  getDashboard: () => request<DashboardSummary>('/api/dashboard/summary'),

  getPatients: (q = '') =>
    request<Patient[]>(`/api/patients${q ? `?q=${encodeURIComponent(q)}` : ''}`),

  createPatient: (payload: Omit<Patient, 'id' | 'createdAt' | 'updatedAt'>) =>
    request<Patient>('/api/patients', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  updatePatient: (id: number, payload: Omit<Patient, 'id' | 'createdAt' | 'updatedAt'>) =>
    request<Patient>(`/api/patients/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  deletePatient: (id: number) =>
    request<void>(`/api/patients/${id}`, { method: 'DELETE' }),

  analyzeScan: (patientId: number, file: File, skipValidation = false, doctorNotes = '') => {
    const form = new FormData();
    form.append('patientId', String(patientId));
    form.append('file', file);
    form.append('skipValidation', String(skipValidation));
    if (doctorNotes.trim()) {
      form.append('doctorNotes', doctorNotes.trim());
    }
    return request<ScanAnalysis>('/api/analyses/predict', {
      method: 'POST',
      body: form,
    });
  },

  getAnalyses: (params: { q?: string; riskLevel?: string; reviewStatus?: string } = {}) => {
    const search = new URLSearchParams();
    if (params.q) search.set('q', params.q);
    if (params.riskLevel) search.set('riskLevel', params.riskLevel);
    if (params.reviewStatus) search.set('reviewStatus', params.reviewStatus);
    const qs = search.toString();
    return request<ScanAnalysis[]>(`/api/analyses${qs ? `?${qs}` : ''}`);
  },

  getAnalysis: (id: number) => request<ScanAnalysis>(`/api/analyses/${id}`),

  getPatientAnalyses: (patientId: number) =>
    request<ScanAnalysis[]>(`/api/analyses/patient/${patientId}`),

  updateReview: (id: number, reviewStatus: string, doctorNotes: string) =>
    request<ScanAnalysis>(`/api/analyses/${id}/review`, {
      method: 'PATCH',
      body: JSON.stringify({ reviewStatus, doctorNotes }),
    }),

  deleteAnalysis: (id: number) =>
    request<void>(`/api/analyses/${id}`, { method: 'DELETE' }),

  downloadPdfReport: async (id: number) => {
    const token = getToken();
    const res = await fetch(`/api/analyses/${id}/report/pdf`, {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
    if (!res.ok) throw new Error('Failed to download PDF report');
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `pancreatic-report-${id}.pdf`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
  },
};

