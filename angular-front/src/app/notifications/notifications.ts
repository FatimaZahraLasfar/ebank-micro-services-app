import { AsyncPipe, DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { catchError, of } from 'rxjs';
import Keycloak from 'keycloak-js';

interface Notification { id: number; title: string; message: string; createdAt: string; }

@Component({
  selector: 'app-notifications',
  imports: [AsyncPipe, DatePipe],
  template: `
    <h2>Notifications</h2>
    @if (items$ | async; as items) {
      <ul class="list-group">
        @for (n of items; track n.id) {
          <li class="list-group-item"><strong>{{ n.title }}</strong> ({{ n.createdAt | date:'short' }})<br>{{ n.message }}</li>
        } @empty { <li class="list-group-item">No notifications yet.</li> }
      </ul>
    }
    @if (error) { <div class="alert alert-danger mt-2">{{ error }}</div> }
  `
})
export class Notifications {
  error = '';
  private readonly clientId = inject(Keycloak).tokenParsed?.['clientId'];
  readonly items$ = inject(HttpClient)
    .get<Notification[]>(`http://localhost:9999/NOTIFICATION-SERVICE/api/notifications/client/${this.clientId}`)
    .pipe(catchError(() => {
      this.error = 'Unable to load notifications.';
      return of([] as Notification[]);
    }));
}
