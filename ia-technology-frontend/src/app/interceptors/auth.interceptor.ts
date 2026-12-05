import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { ToastService } from '../services/toast.service';
import { environment } from '../../environments/environment';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const router      = inject(Router);
  const toast       = inject(ToastService);

  const token = authService.getToken();

  // Only send the JWT to our own Spring backend (never to the AI service or third parties)
  const isApiCall = req.url.startsWith(environment.apiUrl) || req.url.startsWith(environment.authUrl)
    || req.url.startsWith(environment.searchUrl);
  const isAiCall  = req.url.startsWith(environment.aiUrl);
  const isAuthEndpoint = req.url.startsWith(environment.authUrl);

  let authReq = req;
  if (token && isApiCall) {
    authReq = req.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  }

  return next(authReq).pipe(
    catchError((err: HttpErrorResponse) => {
      // The AI service is optional/best-effort: its callers handle failures themselves,
      // so don't pop a global toast on every autocomplete keystroke if it is down or still loading.
      if (isAiCall) {
        return throwError(() => err);
      }

      // Login / register errors are displayed by the form itself.
      if (isAuthEndpoint) {
        return throwError(() => err);
      }

      // 401 = missing / expired / invalid token. The monolith issues a single JWT (no refresh
      // token), so the only option is to sign in again.
      if (err.status === 401) {
        if (authService.isLoggedIn()) {
          toast.showWarning('Votre session a expiré, veuillez vous reconnecter');
          authService.logout();
          router.navigate(['/login']);
        }
        return throwError(() => err);
      }

      switch (err.status) {
        case 0:
          toast.showError('Impossible de joindre le serveur. Vérifiez que le backend est démarré.');
          break;
        case 403:
          toast.showError('Accès refusé : permissions insuffisantes');
          router.navigate(['/unauthorized']);
          break;
        case 404:
          toast.showError('Ressource introuvable');
          break;
        case 409:
          // Conflict géré par le composant appelant
          break;
        case 500:
          toast.showError('Erreur serveur. Veuillez réessayer plus tard.');
          break;
        default:
          if (err.status >= 400) {
            const detail = Array.isArray(err.error?.detail)
              ? err.error.detail.map((d: { msg?: string }) => d.msg).filter(Boolean).join(', ')
              : err.error?.detail;
            const msg = detail || err.error?.message || err.message || 'Une erreur est survenue';
            toast.showError(msg);
          }
      }
      return throwError(() => err);
    })
  );
};
