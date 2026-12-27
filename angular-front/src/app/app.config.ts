import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { registerLocaleData } from '@angular/common';
import localeFr from '@angular/common/locales/fr';
import { ApplicationConfig, LOCALE_ID, provideBrowserGlobalErrorListeners } from '@angular/core';import { provideRouter } from '@angular/router';
import { includeBearerTokenInterceptor } from 'keycloak-angular';
import { provideMarkdown } from 'ngx-markdown';

import { routes } from './app.routes';
import { provideEbankKeycloak } from './config/keycloak.config';
import { loadingInterceptor } from './interceptors/loading.interceptor';
registerLocaleData(localeFr);
export const appConfig: ApplicationConfig = {
  providers: [
    provideEbankKeycloak(),
    { provide: LOCALE_ID, useValue: 'fr' },
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withInterceptors([includeBearerTokenInterceptor, loadingInterceptor])),
    provideMarkdown(),
  ],
};
