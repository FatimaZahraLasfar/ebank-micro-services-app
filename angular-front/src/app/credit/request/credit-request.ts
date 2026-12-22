
import { Component, ChangeDetectorRef, inject } from '@angular/core';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { CreditService } from '../../services/credit.service';

@Component({
  selector: 'app-credit-request',
  imports: [ReactiveFormsModule],
  templateUrl: './credit-request.html',
  styleUrl: './credit-request.css'
})
export class CreditRequestComponent {
  private readonly fb = inject(FormBuilder);
  private readonly creditService = inject(CreditService);
  private readonly cdr = inject(ChangeDetectorRef);

  isSubmitting = false;
  successMessage = '';
  errorMessage = '';

  readonly requestForm = this.fb.nonNullable.group({
    amount: [10000, [Validators.required, Validators.min(0.01)]],
    durationMonths: [12, [Validators.required, Validators.min(1)]]
  });

  submit(): void {
    this.successMessage = '';
    this.errorMessage = '';

    if (this.requestForm.invalid) {
      this.requestForm.markAllAsTouched();
      return;
    }

    this.isSubmitting = true;
    this.cdr.markForCheck();

    this.creditService.submitRequest(this.requestForm.getRawValue()).subscribe({
      next: (request) => {
        this.successMessage =
          `Your request was submitted successfully. Reference: ${request.reference}`;

        this.requestForm.reset({
          amount: 10000,
          durationMonths: 12
        });

        this.isSubmitting = false;
        this.cdr.markForCheck();
      },
      error: (error) => {
        console.error('Credit request submission failed:', error);

        this.errorMessage =
          error.error?.message || 'Unable to submit your request. Please try again.';

        this.isSubmitting = false;
        this.cdr.markForCheck();
      }
    });
  }
}
