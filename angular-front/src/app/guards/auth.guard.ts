import { inject } from '@angular/core';
import {
  ActivatedRouteSnapshot,
  CanActivateFn,
  Router,
  RouterStateSnapshot,
  UrlTree,
} from '@angular/router';
import { AuthGuardData, createAuthGuard } from 'keycloak-angular';

// Confort d'affichage seulement : les vrais droits sont vérifiés par les microservices
const isAllowed = async (
  route: ActivatedRouteSnapshot,
  state: RouterStateSnapshot,
  { authenticated, grantedRoles, keycloak }: AuthGuardData,
): Promise<boolean | UrlTree> => {
  const router = inject(Router);
  if (!authenticated) {
    await keycloak.login({ redirectUri: window.location.origin + state.url });
    return false;
  }
  return grantedRoles.realmRoles.includes(route.data['role']) ? true : router.parseUrl('/');
};

export const roleGuard = createAuthGuard<CanActivateFn>(isAllowed);
