import { ApplicationConfig, LOCALE_ID, provideBrowserGlobalErrorListeners } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import localeEsPe from '@angular/common/locales/es-PE';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { sessionInterceptor } from './core/services/session.interceptor';
import { provideRouter } from '@angular/router';
import { routes } from './app.routes';
import { CLIENT_REPOSITORY } from './core/repositories/client.repository';
import { PAYMENT_REPOSITORY } from './core/repositories/payment.repository';
import { HttpClientRepository } from './core/data-access/http-client.repository';
import { HttpPaymentRepository } from './core/data-access/http-payment.repository';

registerLocaleData(localeEsPe);

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    { provide: LOCALE_ID, useValue: 'es-PE' },
    provideRouter(routes),
    provideHttpClient(withInterceptors([sessionInterceptor])),
    { provide: CLIENT_REPOSITORY, useClass: HttpClientRepository },
    { provide: PAYMENT_REPOSITORY, useClass: HttpPaymentRepository },
  ],
};
