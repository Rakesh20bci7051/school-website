import { Component, HostListener, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AlbumDetailResponse, GalleryImage } from '../site-api.models';
import { SiteApiService } from '../site-api.service';

@Component({
  selector: 'app-album-page',
  imports: [RouterLink],
  templateUrl: './album-page.component.html'
})
export class AlbumPageComponent implements OnInit {
  readonly data = signal<AlbumDetailResponse | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly selectedIndex = signal<number | null>(null);

  constructor(private readonly api: SiteApiService, private readonly route: ActivatedRoute) {}

  ngOnInit(): void {
    this.route.paramMap.subscribe((params) => {
      const id = Number(params.get('id'));
      if (!Number.isSafeInteger(id) || id < 1) {
        this.error.set('That gallery album could not be found.');
        this.loading.set(false);
        return;
      }
      this.load(id);
    });
  }

  load(id: number, page = 0): void {
    this.loading.set(true);
    this.error.set('');
    this.selectedIndex.set(null);
    this.api.album(id, page).subscribe({
      next: (data) => {
        this.data.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('That gallery album could not be found.');
        this.loading.set(false);
      }
    });
  }

  get selectedImage(): GalleryImage | null {
    const index = this.selectedIndex();
    return index === null ? null : this.data()?.images.items[index] ?? null;
  }

  openImage(index: number): void {
    this.selectedIndex.set(index);
  }

  closeViewer(): void {
    this.selectedIndex.set(null);
  }

  showPrevious(): void {
    this.selectedIndex.update((index) => {
      const count = this.data()?.images.items.length ?? 0;
      return index === null || count === 0 ? index : (index + count - 1) % count;
    });
  }

  showNext(): void {
    this.selectedIndex.update((index) => {
      const count = this.data()?.images.items.length ?? 0;
      return index === null || count === 0 ? index : (index + 1) % count;
    });
  }

  closeOnBackdrop(event: MouseEvent): void {
    if (event.target === event.currentTarget) this.closeViewer();
  }

  @HostListener('document:keydown', ['$event'])
  onKeydown(event: KeyboardEvent): void {
    if (this.selectedIndex() === null) return;
    if (event.key === 'Escape') this.closeViewer();
    if (event.key === 'ArrowLeft') this.showPrevious();
    if (event.key === 'ArrowRight') this.showNext();
  }
}
