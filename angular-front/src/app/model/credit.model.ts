export type CreditStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';

export interface CreditRequest {
  id: number;
  reference: string;
  clientId: number;
  amount: number;
  durationMonths: number;
  status: CreditStatus;
  createdAt: string;
  decidedAt: string | null;
  advisorId: string | null;
  decisionReason: string | null;
}

export interface CreditRequestPayload {
  amount: number;
  durationMonths: number;
}

export interface CreditDecisionPayload {
  reason: string;
}

export interface AdvisorStatistics {
  totalRequests: number;
  pendingRequests: number;
  acceptedRequests: number;
  rejectedRequests: number;
  processedRequests: number;
  averageProcessingTimeHours: number;
}

export interface CreditFilters {
  submissionStart?: string;
  submissionEnd?: string;
  decisionStart?: string;
  decisionEnd?: string;
}
