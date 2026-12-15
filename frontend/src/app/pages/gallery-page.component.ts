import { Component, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Album, PageResponse } from '../site-api.models';
import { SiteApiService } from '../site-api.service';

@Component({
  selector: 'app-gallery-page',
  imports: [RouterLink],
  templateUrl: './gallery-page.component.html'
})
export class GalleryPageComponent implements OnInit {
  readonly categories = ['All', 'Campus', 'Classrooms', 'Sports', 'Cultural', 'Achievements'];
  readonly data = signal<PageResponse<Album> | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly activeCategory = signal('All');

  constructor(private readonly api: SiteApiService, private readonly route: ActivatedRoute) {}

  ngOnInit(): void {
    const page = Number(this.route.snapshot.queryParamMap.get('page') ?? 0);
    this.load(Number.isInteger(page) && page >= 0 ? page : 0);
  }

  selectCategory(category: string): void {
    this.activeCategory.set(category);
    this.load(0);
  }

  load(page: number): void {
    this.loading.set(true);
    this.error.set('');
    this.api.gallery(page, this.activeCategory()).subscribe({
      next: (data) => {
        this.data.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('We could not load the gallery. Please try again in a moment.');
        this.loading.set(false);
      }
    });
  }
}
