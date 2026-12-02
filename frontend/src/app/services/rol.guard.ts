import { inject } from '@angular/core';
import { ActivatedRouteSnapshot, Route, Router, UrlTree } from '@angular/router';
import { AuthService } from './auth.service';

export const rolGuard = (
  ruta: Route | ActivatedRouteSnapshot
): boolean | UrlTree => {
  const auth = inject(AuthService);
  const router = inject(Router);

  const roles: string[] = ruta.data?.['roles'] ?? [];

  return roles.length === 0 || auth.tieneRol(...roles)
    ? true
    : router.createUrlTree(['/requerimientos']);
};
