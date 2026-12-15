import { HttpErrorResponse } from '@angular/common/http';
import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AdminApiService } from './admin-api.service';

@Component({
  imports: [FormsModule, RouterLink],
  selector: 'app-admin-login',
  styleUrl: './admin.scss',
  template: `
    <main class="login-page">
      <form class="login-card" (ngSubmit)="login()">
        <a class="admin-brand" routerLink="/" aria-label="Return to school website">
          <span class="admin-brand-mark">GV</span>
          <span><strong>Green Valley</strong><small>School administration</small></span>
        </a>
        <p class="eyebrow">SECURE PORTAL</p>
        <h1>Welcome back</h1>
        <p class="login-intro">Sign in to manage your school website.</p>
        @if (error()) { <p class="notice notice-error" role="alert">{{ error() }}</p> }
        <label>Username
          <input name="username" [(ngModel)]="username" autocomplete="username" required>
        </label>
        <label>Password
          <input name="password" [(ngModel)]="password" type="password" autocomplete="current-password" required>
        </label>
        <button class="button button-primary button-wide" [disabled]="busy()">
          {{ busy() ? 'Signing in…' : 'Sign in securely' }}
        </button>
        <a class="back-link" routerLink="/">← Back to the public website</a>
      </form>
    </main>
  `
})
export class AdminLoginComponent {
  username = '';
  password = '';
  readonly busy = signal(false);
  readonly error = signal('');

  constructor(private readonly api: AdminApiService, private readonly router: Router) {}

  login(): void {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.api.login(this.username, this.password).subscribe({
      next: () => this.api.session().subscribe({
        next: () => this.router.navigate(['/admin']),
        error: () => {
          this.error.set('Those credentials could not be verified. Please try again.');
          this.busy.set(false);
        }
      }),
      error: (error: HttpErrorResponse) => {
        this.error.set(error.error?.message || 'Sign in failed. Please try again.');
        this.busy.set(false);
      }
    });
  }
}
