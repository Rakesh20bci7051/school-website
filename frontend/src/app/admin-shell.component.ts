import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AdminApiService } from './admin-api.service';

const navigation = [
  { path: 'dashboard', label: 'Overview', icon: '⌂' },
  { path: 'content', label: 'Page content', icon: '▤' },
  { path: 'timeline', label: 'Timeline & events', icon: '◷' },
  { path: 'notices', label: 'Notices', icon: '◷' },
  { path: 'gallery', label: 'Gallery', icon: '▧' },
  { path: 'facilities', label: 'Facilities', icon: '⌂' },
  { path: 'fees', label: 'Fee structure', icon: '₹' },
  { path: 'leadership', label: 'Leadership', icon: '♙' },
  { path: 'homepage', label: 'Homepage photos', icon: '▣' },
  { path: 'feedback', label: 'Feedback', icon: '✉' },
  { path: 'archive', label: 'Archive & restore', icon: '↶' },
  { path: 'settings', label: 'Account settings', icon: '⚙' }
];

@Component({
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  selector: 'app-admin-shell',
  styleUrl: './admin.scss',
  template: `
    <div class="admin-layout">
      <aside class="admin-sidebar">
        <a class="admin-brand" routerLink="/">
          <span class="admin-brand-mark">GV</span>
          <span><strong>Green Valley</strong><small>Website admin</small></span>
        </a>
        <div class="sidebar-label">WORKSPACE</div>
        <nav class="admin-nav" aria-label="Admin navigation">
          @for (item of items; track item.path) {
            <a [routerLink]="['/admin', item.path]" routerLinkActive="selected">
              <span class="nav-icon">{{ item.icon }}</span>{{ item.label }}
            </a>
          }
        </nav>
        <div class="sidebar-bottom">
          <a class="public-link" routerLink="/">↗ View public website</a>
          <div class="profile-row"><span class="avatar">{{ username().charAt(0).toUpperCase() || 'A' }}</span>
            <span class="profile-name"><strong>{{ username() || 'Administrator' }}</strong><small>Administrator</small></span>
            <button type="button" class="logout-button" (click)="logout()" aria-label="Sign out">↗</button>
          </div>
        </div>
      </aside>
      <main class="admin-main">
        <header class="admin-topbar">
          <span class="breadcrumb">School website <span>/</span> Administration</span>
          <button type="button" class="button button-quiet" (click)="logout()">Sign out</button>
        </header>
        <section class="admin-content">
          @if (logoutError()) { <div class="notice notice-error" role="alert">{{ logoutError() }}</div> }
          <router-outlet />
        </section>
      </main>
    </div>
  `
})
export class AdminShellComponent implements OnInit {
  readonly items = navigation;
  readonly username = signal('');
  readonly logoutError = signal('');

  constructor(private readonly api: AdminApiService, private readonly router: Router) {}

  ngOnInit(): void {
    this.api.session().subscribe({
      next: (session) => this.username.set(session.username),
      error: () => this.router.navigate(['/admin/login'])
    });
  }

  logout(): void {
    this.logoutError.set('');
    this.api.logout().subscribe({
      next: () => this.router.navigate(['/admin/login']),
      error: (error: HttpErrorResponse) => {
        if (error.status === 401) this.router.navigate(['/admin/login']);
        else this.logoutError.set('Sign out could not be completed. Please try again.');
      }
    });
  }
}
