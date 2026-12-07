import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from '../api/api';
import { AuthService } from './auth.service';

/**
 * Protège une route.
 * - Non connecté → /login?returnUrl=...
 * - Rôle non autorisé (si la route déclare `data: { roles: [...] }`) → page d'accueil du rôle.
 */
export const authGuard: CanActivateFn = (route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (!auth.isLoggedIn()) {
    auth.logout(false);
    return router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
  }

  const roles = route.data?.['roles'] as Role[] | undefined;
  if (roles?.length && !auth.hasRole(...roles)) {
    return router.parseUrl(auth.homeFor(auth.role()));
  }
  return true;
};
