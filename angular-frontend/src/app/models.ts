export interface User {
  id: number;
  username: string;
  email: string;
  role: 'USER' | 'ADMIN';
}

export interface AuthResponse {
  accessToken: string;
  user: User;
}

export interface CreditScore {
  userId: number;
  score: number;
  date: string;
}

export interface ScoreHistory {
  score: number;
  date: string;
}

export interface CreditInsights {
  recommendations: CreditRecommendation[];
  source: 'rules' | 'ai';
}

export interface CreditRecommendation {
  title: string;
  priority: 'HIGH' | 'MEDIUM' | 'LOW';
  impact: string;
  reason: string;
  actionableStep: string;
}

export interface ScorePreview {
  estimatedScore: number;
  currentScore: number | null;
  pointsDelta: number | null;
}

export interface ServiceStatus {
  status: string;
}

export interface CreditProfile {
  onTimePayments: number;
  latePayments: number;
  creditUtilization: number;
  accountAgeMonths: number;
}
