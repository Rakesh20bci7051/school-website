import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { FeedbackRequest, FeedbackResponse, FeedbackType } from '../site-api.models';
import { SiteApiService } from '../site-api.service';

@Component({
  selector: 'app-feedback-page',
  imports: [FormsModule],
  templateUrl: './feedback-page.component.html'
})
export class FeedbackPageComponent implements OnInit {
  readonly reviews = signal<FeedbackResponse['reviews']>([]);
  readonly reviewError = signal('');
  readonly success = signal('');
  readonly error = signal('');
  readonly submitting = signal(false);

  form: FeedbackRequest = {
    type: 'SUGGESTION',
    name: '',
    email: '',
    message: '',
    rating: null,
    website: ''
  };

  constructor(private readonly api: SiteApiService) {}

  ngOnInit(): void {
    this.api.feedback().subscribe({
      next: (response) => this.reviews.set(response.reviews),
      error: () => this.reviewError.set('Approved reviews are temporarily unavailable.')
    });
  }

  onTypeChange(type: FeedbackType): void {
    this.form.type = type;
    if (type !== 'REVIEW') this.form.rating = null;
  }

  submit(): void {
    this.success.set('');
    this.error.set('');
    this.submitting.set(true);
    this.api.submitFeedback(this.form).subscribe({
      next: (response) => {
        this.success.set(response.message);
        this.form = {
          type: 'SUGGESTION',
          name: '',
          email: '',
          message: '',
          rating: null,
          website: ''
        };
        this.submitting.set(false);
      },
      error: (error: HttpErrorResponse) => {
        const message = (error.error as { message?: string } | null)?.message;
        this.error.set(message || 'Your message could not be sent. Please try again.');
        this.submitting.set(false);
      }
    });
  }
}
