import { Component, OnInit, inject } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { CreditService } from '../../services/credit.service';
import { CreditRequest } from '../../model/credit.model';
import { RouterLink } from '@angular/router';
@Component({
  selector: 'app-my-credits',
  imports: [DatePipe, DecimalPipe, RouterLink],
  templateUrl: './my-credits.html',
  styleUrl: './my-credits.css'
})
export class MyCreditsComponent implements OnInit {
  private readonly creditService = inject(CreditService);

  requests: CreditRequest[] = [];
  isLoading = true;
  errorMessage = '';

  get pendingCount(): number {
    return this.requests.filter(request => request.status === 'PENDING').length;
  }

  get processedCount(): number {
    return this.requests.filter(request => request.status !== 'PENDING').length;
  }

  ngOnInit(): void {
    this.loadRequests();
  }

  loadRequests(): void {
    this.isLoading = true;
    this.errorMessage = '';

    this.creditService.getMyRequests().subscribe({
      next: (requests) => {
        this.requests = requests;
        this.isLoading = false;
      },
      error: (error) => {
        this.errorMessage =
          error.error?.message || 'Unable to load your credit requests.';
        this.isLoading = false;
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
