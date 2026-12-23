import { HttpClient } from '@angular/common/http';
import { ChangeDetectorRef, Component, inject } from '@angular/core';

@Component({
  selector: 'app-telegram-link',
  template: `
    <h2>Link Telegram</h2>
    <p>Generate a code, then send <code>/link code</code> to the E-Bank bot within 5 minutes.</p>
    <button class="btn btn-primary" (click)="generate()">Generate code</button>
    @if (code) { <p class="fs-3 mt-3"><code>/link {{ code }}</code></p> }
    @if (error) { <div class="alert alert-danger mt-3">{{ error }}</div> }
  `
})
export class TelegramLink {
  private readonly http = inject(HttpClient);
  private readonly cdr = inject(ChangeDetectorRef);
  code = '';
  error = '';

  generate(): void {
    this.code = this.error = '';
    this.http.post<{ code: string }>('http://localhost:9999/CUSTOMER-SERVICE/telegram/link-code', {})
      .subscribe({
        next: (r) => { this.code = r.code; this.cdr.markForCheck(); },
        error: () => {
          this.error = 'No code was generated. Your account may already be linked.';
          this.cdr.markForCheck();
        }
      });
  }
}
