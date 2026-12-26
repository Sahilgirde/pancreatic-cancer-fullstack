export interface UserInfo {
  id: number;
  username: string;
  email: string;
  fullName: string;
  role: string;
  specialization: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  user: UserInfo;
}

export interface Patient {
  id: number;
  patientCode: string;
  fullName: string;
  age: number;
  gender: string;
  phone?: string;
  email?: string;
  medicalHistory?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ScanAnalysis {
  id: number;
  patientId: number;
  patientCode: string;
  patientName: string;
  patientAge: number;
  patientGender: string;
  analyzedByName: string;
  originalFilename: string;
  imageUrl: string;
  prediction: string;
  confidence: number;
  confidenceLevel: string;
  normalProbability: number;
  tumorProbability: number;
  uncertainty: number;
  rawProbability?: number;
  riskLevel: 'LOW' | 'MODERATE' | 'HIGH' | 'UNKNOWN' | string;
  requiresReview: boolean;
  reviewStatus: string;
  doctorNotes?: string;
  recommendations: string[];
  modelType?: string;
  demoMode: boolean;
  analyzedAt: string;
}

export interface DashboardSummary {
  totalScans: number;
  totalPatients: number;
  tumorDetectedCount: number;
  normalTissueCount: number;
  pendingReviewCount: number;
  highRiskCount: number;
  averageConfidence: number;
  aiServiceOnline: boolean;
  aiModelInfo: Record<string, unknown>;
  recentAnalyses: ScanAnalysis[];
}

