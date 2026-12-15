import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, HostListener, OnInit, signal } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ActivatedRoute, RouterLink } from '@angular/router';
import {
  AboutResponse,
  AdmissionsResponse,
  ContentResponse,
  Facility,
  Notice,
  PageResponse
} from '../site-api.models';
import { SiteApiService } from '../site-api.service';

type InfoPage = 'about' | 'admissions' | 'facilities' | 'notices' | 'contact';

@Component({
  selector: 'app-info-page',
  imports: [DatePipe, DecimalPipe, RouterLink],
  templateUrl: './info-page.component.html'
})
export class InfoPageComponent implements OnInit {
  readonly page: InfoPage;
  readonly aboutData = signal<AboutResponse | null>(null);
  readonly admissionsData = signal<AdmissionsResponse | null>(null);
  readonly facilitiesData = signal<Facility[] | null>(null);
  readonly noticesData = signal<PageResponse<Notice> | null>(null);
  readonly contactData = signal<ContentResponse | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly toast = signal('');
  readonly selectedFacility = signal<Facility | null>(null);
  readonly selectedFacilityIndex = signal(0);

  constructor(
    route: ActivatedRoute,
    private readonly api: SiteApiService,
    private readonly sanitizer: DomSanitizer
  ) {
    this.page = route.snapshot.data['page'] as InfoPage;
  }

  ngOnInit(): void {
    switch (this.page) {
      case 'about':
        this.api.about().subscribe({
          next: (data) => this.finish(() => this.aboutData.set(data)),
          error: () => this.fail()
        });
        break;
      case 'admissions':
        this.api.admissions().subscribe({
          next: (data) => this.finish(() => this.admissionsData.set(data)),
          error: () => this.fail()
        });
        break;
      case 'facilities':
        this.api.facilities().subscribe({
          next: (data) => this.finish(() => this.facilitiesData.set(data)),
          error: () => this.fail()
        });
        break;
      case 'notices':
        this.loadNotices(0);
        break;
      case 'contact':
        this.api.contact().subscribe({
          next: (data) => this.finish(() => this.contactData.set(data)),
          error: () => this.fail()
        });
        break;
    }
  }

  loadNotices(page: number): void {
    this.loading.set(true);
    this.error.set('');
    this.api.notices(page).subscribe({
      next: (data) => this.finish(() => this.noticesData.set(data)),
      error: () => this.fail()
    });
  }

  copy(value: string, label: string): void {
    if (!navigator.clipboard) {
      this.toast.set('Clipboard access is unavailable in this browser.');
      return;
    }
    navigator.clipboard.writeText(value).then(
      () => this.toast.set(`${label} copied.`),
      () => this.toast.set(`Could not copy the ${label.toLowerCase()}.`)
    );
  }

  closeToast(): void {
    this.toast.set('');
  }

  mapEmbedUrl(value: string | undefined): SafeResourceUrl | null {
    if (!value || !/^https:\/\/www\.google\.com\/maps\/embed(?:\?.*)?$/.test(value)) return null;
    return this.sanitizer.bypassSecurityTrustResourceUrl(value);
  }

  googleMapsDirectionsUrl(address: string): string {
    return `https://www.google.com/maps/dir/?api=1&destination=${encodeURIComponent(address)}`;
  }

  openFacilityAlbum(facility: Facility): void {
    this.selectedFacility.set(facility);
    this.selectedFacilityIndex.set(0);
  }

  closeFacilityAlbum(): void {
    this.selectedFacility.set(null);
    this.selectedFacilityIndex.set(0);
  }

  closeFacilityAlbumOnBackdrop(event: MouseEvent): void {
    if (event.target === event.currentTarget) this.closeFacilityAlbum();
  }

  showPreviousFacilityPhoto(): void {
    this.selectedFacilityIndex.update((index) => {
      const count = this.selectedFacility()?.photos.length ?? 0;
      return count ? (index + count - 1) % count : 0;
    });
  }

  showNextFacilityPhoto(): void {
    this.selectedFacilityIndex.update((index) => {
      const count = this.selectedFacility()?.photos.length ?? 0;
      return count ? (index + 1) % count : 0;
    });
  }

  @HostListener('document:keydown', ['$event'])
  onFacilityAlbumKeydown(event: KeyboardEvent): void {
    if (!this.selectedFacility()) return;
    if (event.key === 'Escape') this.closeFacilityAlbum();
    if (event.key === 'ArrowLeft') this.showPreviousFacilityPhoto();
    if (event.key === 'ArrowRight') this.showNextFacilityPhoto();
  }

  private finish(update: () => void): void {
    update();
    this.loading.set(false);
    this.error.set('');
  }

  private fail(): void {
    this.loading.set(false);
    this.error.set('We could not load this page. Please try again in a moment.');
  }
}
