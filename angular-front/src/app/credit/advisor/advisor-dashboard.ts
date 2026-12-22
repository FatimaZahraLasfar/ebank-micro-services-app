
import { DatePipe, DecimalPipe } from '@angular/common';
import {
  ChangeDetectorRef,
  Component,
  OnInit,
  inject
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';

import {
  AdvisorStatistics,
  CreditFilters,
  CreditRequest,
  CreditStatus
} from '../../model/credit.model';
import { CreditService } from '../../services/credit.service';

@Component({
  selector: 'app-advisor-dashboard',
  imports: [DatePipe, DecimalPipe, FormsModule],
  templateUrl: './advisor-dashboard.html',
  styleUrl: './advisor-dashboard.css'
})
export class AdvisorDashboardComponent implements OnInit {
  private readonly creditService = inject(CreditService);
  private readonly cdr = inject(ChangeDetectorRef);

  requests: CreditRequest[] = [];

  statistics: AdvisorStatistics = {
    totalRequests: 0,
    pendingRequests: 0,
    acceptedRequests: 0,
    rejectedRequests: 0,
    processedRequests: 0,
    averageProcessingTimeHours: 0
  };

  submissionStart = '';
  submissionEnd = '';
  decisionStart = '';
  decisionEnd = '';

  isLoading = false;
  isProcessing = false;
  errorMessage = '';
  successMessage = '';

  selectedRequest: CreditRequest | null = null;
  decision: 'ACCEPTED' | 'REJECTED' = 'ACCEPTED';
  decisionReason = '';

  ngOnInit(): void {
    this.loadDashboard();
  }

  loadDashboard(): void {
    this.errorMessage = '';

    const rangeError = this.validateDateRanges();

    if (rangeError) {
      this.errorMessage = rangeError;
      this.cdr.markForCheck();
      return;
    }

    const filters = this.buildFilters();

    this.isLoading = true;
    this.cdr.markForCheck();

    forkJoin({
      requests: this.creditService.getAdvisorRequests(filters),
      statistics: this.creditService.getAdvisorStatistics(filters)
    }).subscribe({
      next: ({ requests, statistics }) => {
        this.requests = requests;
        this.statistics = statistics;
        this.isLoading = false;
        this.cdr.markForCheck();

        console.log('Advisor dashboard loaded:', {
          requests,
          statistics
        });
      },
      error: (error) => {
        console.error('Advisor dashboard loading failed:', error);

        this.errorMessage =
          error.error?.message ||
          `Unable to load advisor data (HTTP ${error.status || 'unknown'}). Please check your access and try again.`;

        this.isLoading = false;
        this.cdr.markForCheck();
      }
    });
  }

  clearFilters(): void {
    this.submissionStart = '';
    this.submissionEnd = '';
    this.decisionStart = '';
    this.decisionEnd = '';

    this.loadDashboard();
  }

  openDecision(
    request: CreditRequest,
    decision: 'ACCEPTED' | 'REJECTED'
  ): void {
    this.selectedRequest = request;
    this.decision = decision;
    this.decisionReason = '';
    this.errorMessage = '';
    this.successMessage = '';
  }

  cancelDecision(): void {
    if (!this.isProcessing) {
      this.selectedRequest = null;
      this.decisionReason = '';
    }
  }

  confirmDecision(): void {
    if (!this.selectedRequest || this.isProcessing) {
      return;
    }

    const reason = this.decisionReason.trim();

    if (!reason) {
      this.errorMessage = 'Please enter a reason for this decision.';
      this.cdr.markForCheck();
      return;
    }

    this.isProcessing = true;
    this.errorMessage = '';
    this.cdr.markForCheck();

    const action = this.decision === 'ACCEPTED'
      ? this.creditService.acceptRequest(
        this.selectedRequest.reference,
        { reason }
      )
      : this.creditService.rejectRequest(
        this.selectedRequest.reference,
        { reason }
      );

    action.subscribe({
      next: (updatedRequest) => {
        this.successMessage =
          `${updatedRequest.reference} was ${this.decision.toLowerCase()} successfully.`;

        this.selectedRequest = null;
        this.decisionReason = '';
        this.isProcessing = false;

        this.cdr.markForCheck();
        this.loadDashboard();
      },
      error: (error) => {
        console.error('Credit decision failed:', error);

        this.errorMessage =
          error.error?.message ||
          `The decision could not be saved (HTTP ${error.status || 'unknown'}).`;

        this.isProcessing = false;
        this.cdr.markForCheck();
      }
    });
  }

  statusClass(status: CreditStatus): string {
    switch (status) {
      case 'ACCEPTED':
        return 'bg-success';
      case 'REJECTED':
        return 'bg-danger';
      default:
        return 'bg-warning text-dark';
    }
  }

  private buildFilters(): CreditFilters {
    return {
      submissionStart: this.toIso(this.submissionStart),
      submissionEnd: this.toIso(this.submissionEnd),
      decisionStart: this.toIso(this.decisionStart),
      decisionEnd: this.toIso(this.decisionEnd)
    };
  }

  private toIso(value: string): string | undefined {
    return value ? new Date(value).toISOString() : undefined;
  }

  private validateDateRanges(): string | null {
    const ranges: Array<[string, string, string]> = [
      [this.submissionStart, this.submissionEnd, 'Submission'],
      [this.decisionStart, this.decisionEnd, 'Decision']
    ];

    for (const [start, end, label] of ranges) {
      if (
        start &&
        end &&
        new Date(start).getTime() > new Date(end).getTime()
      ) {
        return `${label} start must be before or equal to ${label.toLowerCase()} end.`;
      }
    }

    return null;
  }
}
