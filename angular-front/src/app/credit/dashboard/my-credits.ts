
import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { CreditService } from '../../services/credit.service';
import { CreditRequest } from '../../model/credit.model';

@Component({
  selector: 'app-my-credits',
  imports: [DatePipe, DecimalPipe, RouterLink],
  templateUrl: './my-credits.html',
  styleUrl: './my-credits.css'
})
export class MyCreditsComponent implements OnInit {
  private readonly creditService = inject(CreditService);
  private readonly cdr = inject(ChangeDetectorRef);

  requests: CreditRequest[] = [];
  isLoading = true;
  errorMessage = '';

  get pendingCount(): number {
    return this.requests.filter(r => r.status === 'PENDING').length;
  }

  get processedCount(): number {
    return this.requests.filter(r => r.status !== 'PENDING').length;
  }

  ngOnInit(): void {
    this.loadRequests();
  }

  loadRequests(): void {
    this.isLoading = true;
    this.errorMessage = '';
    this.cdr.markForCheck();

    this.creditService.getMyRequests().subscribe({
      next: (requests) => {
        this.requests = requests;
        this.isLoading = false;
        this.cdr.markForCheck();
      },
      error: (error) => {
        console.error('Failed to load credit requests:', error);

        this.errorMessage =
          error.error?.message || 'Unable to load your credit requests.';

        this.isLoading = false;
        this.cdr.markForCheck();
      }
    });
  }

  statusClass(status: string): string {
    switch (status) {
      case 'ACCEPTED': return 'bg-success';
      case 'REJECTED': return 'bg-danger';
      default: return 'bg-warning text-dark';
    }
  }
}
