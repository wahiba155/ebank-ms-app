/**
 * URLs des API exposées par la Gateway (port 9999).
 * Les noms de services correspondent aux serviceId enregistrés dans Eureka.
 */
export const API_CONFIG = {
  gatewayUrl: 'http://localhost:9999',
  ebankServicePath: '/EBANK-SERVICE',
  customerServicePath: '/CUSTOMER-SERVICE',
  botServicePath: '/EBANKBOT-SERVICE',
  creditServicePath: '/CREDIT-SERVICE',
  notificationServicePath: '/NOTIFICATION-SERVICE',
} as const;
