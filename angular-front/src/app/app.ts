import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import Keycloak from 'keycloak-js';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  private readonly keycloak = inject(Keycloak);

  get username(): string {
    return this.keycloak.tokenParsed?.['preferred_username'] ?? 'User';
  }

  get roles(): string[] {
    return this.keycloak.realmAccess?.roles ?? [];
  }

  get isClient(): boolean {
    return this.roles.includes('CLIENT');
  }

  get isAdvisor(): boolean {
    return this.roles.includes('ADVISOR');
  }

  logout(): void {
    this.keycloak.logout({
      redirectUri: window.location.origin
    });
  }
}
