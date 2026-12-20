import { HttpErrorResponse } from '@angular/common/http';

/**
 * Extrait un message d'erreur lisible à partir d'une HttpErrorResponse.
 */
export function getHttpErrorMessage(error: HttpErrorResponse): string {
  if (error.status === 0) {
    return 'Impossible de contacter le serveur. Vérifiez que la Gateway et les microservices sont démarrés.';
  }

  if (typeof error.error === 'string' && error.error.trim().length > 0) {
    return error.error;
  }

  if (error.error && typeof error.error === 'object' && 'message' in error.error) {
    const message = (error.error as { message?: unknown }).message;
    if (typeof message === 'string' && message.trim().length > 0) {
      return message;
    }
  }

  return error.statusText || `Erreur HTTP ${error.status}`;
}
