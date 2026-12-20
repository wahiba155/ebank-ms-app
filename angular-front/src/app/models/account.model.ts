/**
 * Modèle correspondant à l'entité BankAccount de ebank-service.
 */
export interface Account {
  id: string;
  createdAt?: string;
  balance: number;
  type: string;
  customerId: number;
  customer?: CustomerSummary | null;
}

export interface CustomerSummary {
  id: number;
  name: string;
  email: string;
}

/**
 * Corps envoyé à POST /accounts.
 * L'id et la date de création sont générés par le backend.
 */
export interface AccountRequest {
  balance: number;
  type: string;
  customerId: number;
}
