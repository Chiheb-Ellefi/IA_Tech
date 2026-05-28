import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { ToastService } from '../services/toast.service';

let isRefreshing = false;

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const router      = inject(Router);
  const toast       = inject(ToastService);

  const token = authService.getToken();

  // Add Authorization header if token exists
  let authReq = req;
  if (token) {
    authReq = req.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  }

  return next(authReq).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && !req.url.includes('/oauth2/token')) {
        if (!isRefreshing) {
          isRefreshing = true;
          return authService.refreshToken().pipe(
            switchMap((res: any) => {
              isRefreshing = false;
              // Retry the original request with the new token
              const newReq = req.clone({ setHeaders: { Authorization: `Bearer ${res.access_token}` } });
              return next(newReq);
            }),
            catchError((refreshErr) => {
              isRefreshing = false;
              toast.showWarning('Votre session a expiré, veuillez vous reconnecter');
              authService.logout();
              router.navigate(['/login']);
              return throwError(() => refreshErr);
            })
          );
        }
      }

      switch (err.status) {
        case 0:
          toast.showError('Vérifiez votre connexion internet');
          break;
        case 401:
          if (req.url.includes('/oauth2/token')) {
            toast.showWarning('Identifiants incorrects ou session expirée');
            authService.logout();
            router.navigate(['/login']);
          }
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
          if (err.status >= 400 && err.status !== 401) {
            const msg = err.error?.message || err.message || 'Une erreur est survenue';
            toast.showError(msg);
          }
      }
      return throwError(() => err);
    })
  );
};
