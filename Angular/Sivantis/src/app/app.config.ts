import { ApplicationConfig, importProvidersFrom, inject, provideAppInitializer, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withInMemoryScrolling, withRouterConfig } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { OAuthModule } from 'angular-oauth2-oidc';
import { routes } from './app.routes';
import { NgbModule } from '@ng-bootstrap/ng-bootstrap';
import { RECAPTCHA_V3_SITE_KEY, RecaptchaV3Module } from 'ng-recaptcha-2';
import { environment } from '../Environment/environment';
import { jwtInterceptor } from './Interceptor/jwt-interceptor';
import { firstValueFrom } from 'rxjs';
import { AuthenticationService } from './Services/Authentication/authentication-service';
import { AnvilBatchExecutor, BatchExecutor, WalletBatchExecutor } from './Services/Blockchain/SmartContracts/BatchExecutor/batch-executor-service';


  
  const oauthModule = OAuthModule.forRoot();

  const recaptchaProviders = environment.ReCaptcha_Site_Key
  ? [{ provide: RECAPTCHA_V3_SITE_KEY, useValue: environment.ReCaptcha_Site_Key }]
  : [];

export const appConfig: ApplicationConfig = {
  providers: [
    provideAppInitializer(() => {
      const authService = inject(AuthenticationService);
      return firstValueFrom(authService.checkInitialAuth());
    }),
    {provide: BatchExecutor, useClass: environment.production
      ? WalletBatchExecutor
      : AnvilBatchExecutor,
    },

    provideBrowserGlobalErrorListeners(),
    provideRouter(
      routes,
      withInMemoryScrolling({
        scrollPositionRestoration: 'enabled',
        anchorScrolling: 'enabled',
      }),
      withRouterConfig({
        onSameUrlNavigation: 'reload',
      })
    ),
    recaptchaProviders,
    provideHttpClient(withInterceptors([jwtInterceptor])),
    importProvidersFrom(
      oauthModule,
      NgbModule,
      RecaptchaV3Module,
    )
  ]
};