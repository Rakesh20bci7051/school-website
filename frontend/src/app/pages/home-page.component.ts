import { Component, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { HomeResponse } from '../site-api.models';
import { SiteApiService } from '../site-api.service';

@Component({
  selector: 'app-home-page',
  imports: [DatePipe, RouterLink],
  templateUrl: './home-page.component.html'
})
export class HomePageComponent implements OnInit {
  readonly data = signal<HomeResponse | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');

  constructor(private readonly api: SiteApiService) {}

  ngOnInit(): void {
    this.api.home().subscribe({
      next: (data) => {
        this.data.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('We could not load school information. Please try again in a moment.');
        this.loading.set(false);
      }
    });
  }

  get mainAlbum(): HomeResponse['featuredAlbums'][number] | null {
    return this.data()?.featuredAlbums[0] ?? null;
  }

  get secondAlbum(): HomeResponse['featuredAlbums'][number] | null {
    return this.data()?.featuredAlbums[1] ?? null;
  }
}
