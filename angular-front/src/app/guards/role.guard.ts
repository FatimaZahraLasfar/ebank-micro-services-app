import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import Keycloak from 'keycloak-js';

function hasRealmRole(role: 'CLIENT' | 'ADVISOR'): boolean {
  const keycloak = inject(Keycloak);
  return Boolean(
    keycloak.authenticated &&
    keycloak.realmAccess?.roles?.includes(role)
  );
}

export const clientGuard: CanActivateFn = () => {
  const router = inject(Router);
  return hasRealmRole('CLIENT') ? true : router.parseUrl('/accounts');
};

export const advisorGuard: CanActivateFn = () => {
  const router = inject(Router);
  return hasRealmRole('ADVISOR') ? true : router.parseUrl('/accounts');
};
