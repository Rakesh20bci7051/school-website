import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { NavigationEnd, NavigationStart, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import { ContentResponse } from './site-api.models';
import { SiteApiService } from './site-api.service';

@Component({
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App implements OnInit {
  readonly currentYear = new Date().getFullYear();
  readonly content = signal<ContentResponse['content']>({});
  readonly apiError = signal('');
  readonly menuOpen = signal(false);
  readonly isAdminRoute = signal(false);
  private contentLoaded = false;
  private readonly destroyRef = inject(DestroyRef);

  constructor(private readonly api: SiteApiService, private readonly router: Router) {}

  ngOnInit(): void {
    this.router.events.pipe(
      filter((event) => event instanceof NavigationStart || event instanceof NavigationEnd),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe((event) => {
      const url = event instanceof NavigationEnd ? event.urlAfterRedirects : event.url;
      this.isAdminRoute.set(url.replace(/^\/+/, '').startsWith('admin'));
      if (event instanceof NavigationEnd && !this.isAdminRoute()) this.loadContactContent();
    });
  }

  toggleMenu(): void {
    this.menuOpen.update((open) => !open);
  }

  closeMenu(): void {
    this.menuOpen.set(false);
  }

  private loadContactContent(): void {
    if (this.contentLoaded) return;
    this.contentLoaded = true;
    this.api.contact().subscribe({
      next: (response) => this.content.set(response.content),
      error: () => this.apiError.set('School information is temporarily unavailable.')
    });
  }
}
