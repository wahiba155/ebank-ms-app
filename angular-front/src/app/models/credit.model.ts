export type CreditStatus = 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';

export const STATUS_LABELS: Record<CreditStatus, string> = {
  EN_ATTENTE: 'En attente',
  ACCEPTEE: 'Acceptée',
  REFUSEE: 'Refusée',
};

export interface Credit {
  reference: string;
  clientUsername: string;
  amount: number;
  durationMonths: number;
  channel: 'ANGULAR' | 'TELEGRAM';
  status: CreditStatus;
  decisionReason: string | null;
  createdAt: string;
  decidedAt: string | null;
}

export interface CreditDashboard {
  pending: number;
  accepted: number;
  refused: number;
  averageDelaySeconds: number | null;
}

export interface ClientNotification {
  id: number;
  reference: string;
  message: string;
  createdAt: string;
  seen: boolean;
}
