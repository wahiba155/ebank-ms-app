export enum RequestStatus {
  SUCCESS = 'SUCCESS',
  ERROR = 'ERROR',
}

/**
 * État d'une requête HTTP : succès avec données, ou erreur avec message.
 */
export interface RequestState<T> {
  status: RequestStatus;
  data?: T;
  errorMessage?: string;
}
