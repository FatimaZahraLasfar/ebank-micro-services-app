
import {
  ApplicationConfig,
  provideBrowserGlobalErrorListeners
} from '@angular/core';

import { provideRouter } from '@angular/router';
import {
  provideHttpClient,
  withInterceptors
} from '@angular/common/http';

import {
  provideKeycloak,
  includeBearerTokenInterceptor,
  INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG
} from 'keycloak-angular';

import { provideMarkdown } from 'ngx-markdown';
import { routes } from './app.routes';
import { loadingInterceptorInterceptor } from './interceptors/loading-interceptor-interceptor';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),

    provideRouter(routes),
    provideMarkdown(),

    provideKeycloak({
      config: {
        url: 'http://localhost:8080',
        realm: 'ebank-realm',
        clientId: 'ebank-angular'
      },
      initOptions: {
        onLoad: 'login-required',
        pkceMethod: 'S256'
      }
    }),

    {
      provide: INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG,
      useValue: [
        {
          urlPattern: /^http:\/\/localhost:(8056|8058|8059|9999)(\/.*)?$/i
        }
      ]
    },

    provideHttpClient(
      withInterceptors([
        loadingInterceptorInterceptor,
        includeBearerTokenInterceptor
      ])
    )
  ]
};
