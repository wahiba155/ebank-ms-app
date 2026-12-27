import {
  INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG,
  IncludeBearerTokenCondition,
  createInterceptorCondition,
  provideKeycloak,
} from 'keycloak-angular';

// Le jeton n'est envoyé qu'à la Gateway
const gatewayOnly = createInterceptorCondition<IncludeBearerTokenCondition>({
  urlPattern: /^http:\/\/localhost:9999(\/.*)?$/i,
});

export const provideEbankKeycloak = () =>
  provideKeycloak({
    config: { url: 'http://localhost:8080', realm: 'ebank', clientId: 'angular-front' },
    initOptions: {
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
    },
    providers: [{ provide: INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG, useValue: [gatewayOnly] }],
  });
