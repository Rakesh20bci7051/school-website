import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  AdminAlbum,
  AdminArchive,
  AdminContentItem,
  AdminDashboard,
  AdminFacility,
  AdminFeedback,
  AdminFeedbackStatus,
  AdminFeedbackType,
  AdminFee,
  AdminGalleryImage,
  AdminHomeImage,
  AdminLeader,
  AdminNotice,
  AdminTimelineEntry
} from './admin-api.models';
import { AdminApiService } from './admin-api.service';

type ArchiveGroup = { label: string; items: AdminArchive[keyof AdminArchive] };

@Component({
  imports: [FormsModule],
  selector: 'app-admin-page',
  styleUrl: './admin.scss',
  templateUrl: './admin-page.component.html'
})
export class AdminPageComponent implements OnInit {
  private readonly destroyRef = inject(DestroyRef);
  readonly section = signal('dashboard');
  readonly loading = signal(false);
  readonly error = signal('');
  readonly success = signal('');
  readonly dashboard = signal<AdminDashboard | null>(null);

  readonly contentItems = signal<AdminContentItem[]>([]);
  contentValues: Record<string, string> = {};

  readonly notices = signal<AdminNotice[]>([]);
  noticePage = 0;
  noticePages = 0;
  noticeForm = this.emptyNotice();
  noticeFile: File | null = null;
  removeNoticeAttachment = false;

  readonly albums = signal<AdminAlbum[]>([]);
  albumPage = 0;
  albumPages = 0;
  albumForm = this.emptyAlbum();
  readonly selectedAlbumId = signal<number | null>(null);
  readonly albumImages = signal<AdminGalleryImage[]>([]);
  albumImagePage = 0;
  albumImagePages = 0;
  albumFiles: File[] = [];
  albumCaption = '';

  readonly facilities = signal<AdminFacility[]>([]);
  facilityForm = this.emptyFacility();
  readonly selectedFacilityId = signal<number | null>(null);
  facilityFiles: File[] = [];

  readonly fees = signal<AdminFee[]>([]);
  feeForm = this.emptyFee();

  readonly leaders = signal<AdminLeader[]>([]);
  leaderForm = this.emptyLeader();
  leaderPhoto: File | null = null;

  readonly timelineEntries = signal<AdminTimelineEntry[]>([]);
  timelineForm = this.emptyTimelineEntry();

  readonly homeImages = signal<AdminHomeImage[]>([]);
  homeFiles: File[] = [];

  readonly feedback = signal<AdminFeedback[]>([]);
  feedbackType: AdminFeedbackType | '' = '';
  feedbackPage = 0;
  feedbackPages = 0;

  readonly archiveData = signal<AdminArchive | null>(null);
  currentPassword = '';
  newPassword = '';
  confirmPassword = '';
  readonly categories = ['Campus', 'Classrooms', 'Sports', 'Cultural', 'Achievements'];
  readonly feedbackTypes: { value: AdminFeedbackType | ''; label: string }[] = [
    { value: '', label: 'All feedback' },
    { value: 'SUGGESTION', label: 'Suggestions' },
    { value: 'COMPLAINT', label: 'Concerns' },
    { value: 'REVIEW', label: 'Public reviews' }
  ];

  constructor(private readonly api: AdminApiService, private readonly route: ActivatedRoute) {}

  sectionTitle(): string {
    const titles: Record<string, string> = {
      dashboard: 'Overview',
      content: 'Page content',
      notices: 'Notices',
      gallery: 'Gallery',
      facilities: 'Facilities',
      fees: 'Fee structure',
      leadership: 'Leadership',
      timeline: 'Timeline & events',
      homepage: 'Homepage photos',
      feedback: 'Feedback',
      archive: 'Archive & restore',
      settings: 'Account settings'
    };
    return titles[this.section()] || 'Administration';
  }

  sectionDescription(): string {
    const descriptions: Record<string, string> = {
      dashboard: 'A clear view of what needs your attention.',
      content: 'Edit the school information that appears throughout the website.',
      notices: 'Publish important announcements for students and families.',
      gallery: 'Curate albums and photos from school life.',
      facilities: 'Showcase the spaces and services that make your campus special.',
      fees: 'Keep the published fee structure accurate and up to date.',
      leadership: 'Introduce the people guiding your school community.',
      timeline: 'Record school milestones and completed events for the Our story page.',
      homepage: 'Choose the campus images families see first.',
      feedback: 'Listen, respond, and decide which reviews appear publicly.',
      archive: 'Recover items that were previously removed from the website.',
      settings: 'Keep your administrator account secure.'
    };
    return descriptions[this.section()] || '';
  }

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const section = params.get('section') || 'dashboard';
      this.section.set(section);
      this.error.set('');
      this.success.set('');
      this.loadSection();
    });
  }

  loadSection(): void {
    this.loading.set(true);
    this.error.set('');
    switch (this.section()) {
      case 'dashboard':
        this.api.dashboard().subscribe({ next: (data) => this.finish(() => this.dashboard.set(data)), error: (e) => this.fail(e) });
        break;
      case 'content':
        this.api.content().subscribe({
          next: (data) => this.finish(() => {
            this.contentItems.set(data.items);
            this.contentValues = Object.fromEntries(data.items.map((item) => [item.key, item.value || '']));
          }),
          error: (e) => this.fail(e)
        });
        break;
      case 'notices': this.loadNotices(0); break;
      case 'gallery': this.loadAlbums(0); break;
      case 'facilities':
        this.api.facilities().subscribe({ next: (data) => this.finish(() => this.facilities.set(data)), error: (e) => this.fail(e) });
        break;
      case 'fees':
        this.api.fees().subscribe({ next: (data) => this.finish(() => this.fees.set(data)), error: (e) => this.fail(e) });
        break;
      case 'leadership':
        this.api.leadership().subscribe({ next: (data) => this.finish(() => this.leaders.set(data)), error: (e) => this.fail(e) });
        break;
      case 'timeline': this.loadTimelineEntries(); break;
      case 'homepage':
        this.api.homeImages().subscribe({ next: (data) => this.finish(() => this.homeImages.set(data)), error: (e) => this.fail(e) });
        break;
      case 'feedback': this.loadFeedback(0); break;
      case 'archive':
        this.api.archive().subscribe({ next: (data) => this.finish(() => this.archiveData.set(data)), error: (e) => this.fail(e) });
        break;
      case 'settings': this.loading.set(false); break;
      default: this.loading.set(false);
    }
  }

  saveContent(): void {
    this.run(this.api.saveContent(this.contentValues), 'School page content saved.');
  }

  editNotice(notice?: AdminNotice): void {
    this.noticeForm = notice ? { ...notice } : this.emptyNotice();
    this.noticeFile = null;
    this.removeNoticeAttachment = false;
  }

  saveNotice(): void {
    const form = new FormData();
    if (this.noticeForm.id) form.append('id', String(this.noticeForm.id));
    form.append('title', this.noticeForm.title);
    form.append('content', this.noticeForm.content);
    form.append('noticeDate', this.noticeForm.noticeDate);
    form.append('removeAttachment', String(this.removeNoticeAttachment));
    if (this.noticeFile) form.append('attachment', this.noticeFile);
    this.run(this.api.saveNotice(form), 'Notice saved.', () => {
      this.editNotice();
      this.loadNotices(this.noticePage);
    });
  }

  archiveNotice(notice: AdminNotice): void {
    if (window.confirm(`Archive “${notice.title}”? It can be restored later.`)) {
      this.run(this.api.archiveNotice(notice.id), 'Notice moved to archive.', () => this.loadNotices(this.noticePage));
    }
  }

  loadNotices(page: number): void {
    this.noticePage = page;
    this.api.notices(page).subscribe({
      next: (data) => this.finish(() => {
        this.notices.set(data.items);
        this.noticePages = data.totalPages;
      }),
      error: (e) => this.fail(e)
    });
  }

  editAlbum(album?: AdminAlbum): void {
    this.albumForm = album ? { ...album } : this.emptyAlbum();
    if (album) {
      this.selectedAlbumId.set(album.id);
      this.loadAlbumImages(album.id, 0);
    } else {
      this.selectedAlbumId.set(null);
      this.albumImages.set([]);
    }
  }

  saveAlbum(): void {
    this.run(this.api.saveAlbum(this.albumForm), 'Album saved.', (album) => {
      this.albumForm = { ...album };
      this.selectedAlbumId.set(album.id);
      this.loadAlbums(this.albumPage);
      this.loadAlbumImages(album.id, 0);
    });
  }

  archiveAlbum(album: AdminAlbum): void {
    if (window.confirm(`Archive “${album.title}” and its photos?`)) {
      this.run(this.api.archiveAlbum(album.id), 'Album moved to archive.', () => {
        if (this.selectedAlbumId() === album.id) this.editAlbum();
        this.loadAlbums(this.albumPage);
      });
    }
  }

  loadAlbums(page: number): void {
    this.albumPage = page;
    this.api.albums(page).subscribe({
      next: (data) => this.finish(() => {
        this.albums.set(data.items);
        this.albumPages = data.totalPages;
      }),
      error: (e) => this.fail(e)
    });
  }

  loadAlbumImages(id: number, page: number): void {
    this.albumImagePage = page;
    this.api.albumImages(id, page).subscribe({
      next: (data) => this.finish(() => {
        this.albumImages.set(data.items);
        this.albumImagePages = data.totalPages;
      }),
      error: (e) => this.fail(e)
    });
  }

  uploadAlbumImages(): void {
    const id = this.selectedAlbumId();
    if (!id || !this.albumFiles.length) return;
    const form = new FormData();
    this.albumFiles.forEach((file) => form.append('files', file));
    form.append('caption', this.albumCaption);
    this.run(this.api.uploadAlbumImages(id, form), 'Photo upload complete.', (result) => {
      this.success.set(`${result.uploaded} uploaded${result.rejected ? ` · ${result.rejected} rejected` : ''}.`);
      this.albumFiles = [];
      this.loadAlbumImages(id, this.albumImagePage);
      this.loadAlbums(this.albumPage);
    });
  }

  archiveImage(image: AdminGalleryImage): void {
    if (window.confirm('Archive this photo?')) {
      this.run(this.api.archiveAlbumImage(image.id), 'Photo moved to archive.', () => {
        const id = this.selectedAlbumId();
        if (id) this.loadAlbumImages(id, this.albumImagePage);
        this.loadAlbums(this.albumPage);
      });
    }
  }

  saveFacility(): void {
    this.run(this.api.saveFacility(this.facilityForm), 'Facility saved.', (facility) => {
      this.facilityForm = { ...facility };
      this.selectedFacilityId.set(facility.id);
      this.loadFacilities();
    });
  }

  editFacility(facility?: AdminFacility): void {
    this.facilityForm = facility ? { ...facility } : this.emptyFacility();
    this.selectedFacilityId.set(facility?.id ?? null);
    this.facilityFiles = [];
  }

  uploadFacilityPhotos(): void {
    const id = this.selectedFacilityId();
    if (!id || !this.facilityFiles.length) return;
    const form = new FormData();
    this.facilityFiles.forEach((file) => form.append('photos', file));
    this.run(this.api.uploadFacilityPhotos(id, form), 'Facility photo upload complete.', (result) => {
      this.success.set(`${result.uploaded} uploaded${result.rejected ? ` · ${result.rejected} rejected` : ''}.`);
      this.facilityFiles = [];
      this.loadFacilities();
    });
  }

  removeFacilityPhoto(facility: AdminFacility, url: string): void {
    if (window.confirm('Remove this facility photo?')) {
      const path = url.split('/uploads/')[1] || url;
      this.run(this.api.removeFacilityPhoto(facility.id, path), 'Photo removed.', () => this.loadFacilities());
    }
  }

  archiveFacility(facility: AdminFacility): void {
    if (window.confirm(`Archive “${facility.name}”?`)) {
      this.run(this.api.archiveFacility(facility.id), 'Facility archived.', () => this.loadFacilities());
    }
  }

  loadFacilities(): void {
    this.api.facilities().subscribe({ next: (data) => this.finish(() => this.facilities.set(data)), error: (e) => this.fail(e) });
  }

  saveFee(): void {
    this.run(this.api.saveFee(this.feeForm), 'Fee row saved.', () => {
      this.feeForm = this.emptyFee();
      this.api.fees().subscribe({ next: (data) => this.fees.set(data), error: (e) => this.fail(e) });
    });
  }

  editFee(fee?: AdminFee): void {
    this.feeForm = fee ? { ...fee } : this.emptyFee();
  }

  archiveFee(fee: AdminFee): void {
    if (window.confirm(`Archive the fee row for ${fee.className}?`)) {
      this.run(this.api.archiveFee(fee.id), 'Fee row archived.', () => {
        this.api.fees().subscribe({ next: (data) => this.fees.set(data), error: (e) => this.fail(e) });
      });
    }
  }

  saveLeader(): void {
    this.run(this.api.saveLeader(this.leaderForm), 'Leadership profile saved.', (leader) => {
      if (this.leaderPhoto) {
        const form = new FormData();
        form.append('photo', this.leaderPhoto);
        this.run(this.api.uploadLeaderPhoto(leader.id, form), 'Leadership profile and photo saved.', () => this.loadLeadership());
      } else {
        this.leaderForm = this.emptyLeader();
        this.loadLeadership();
      }
    });
  }

  editLeader(leader?: AdminLeader): void {
    this.leaderForm = leader ? { ...leader } : this.emptyLeader();
    this.leaderPhoto = null;
  }

  archiveLeader(leader: AdminLeader): void {
    if (window.confirm(`Archive ${leader.name}’s profile?`)) {
      this.run(this.api.archiveLeader(leader.id), 'Leadership profile archived.', () => this.loadLeadership());
    }
  }

  loadLeadership(): void {
    this.api.leadership().subscribe({ next: (data) => this.finish(() => {
      this.leaders.set(data);
      this.leaderForm = this.emptyLeader();
      this.leaderPhoto = null;
    }), error: (e) => this.fail(e) });
  }

  saveTimelineEntry(): void {
    this.run(this.api.saveTimelineEntry(this.timelineForm), 'Timeline entry saved.', () => {
      this.timelineForm = this.emptyTimelineEntry();
      this.loadTimelineEntries();
    });
  }

  editTimelineEntry(entry?: AdminTimelineEntry): void {
    this.timelineForm = entry ? { ...entry } : this.emptyTimelineEntry();
  }

  archiveTimelineEntry(entry: AdminTimelineEntry): void {
    if (window.confirm(`Archive “${entry.title}”? It can be restored later.`)) {
      this.run(this.api.archiveTimelineEntry(entry.id), 'Timeline entry archived.', () => {
        this.loadTimelineEntries();
      });
    }
  }

  loadTimelineEntries(): void {
    this.api.timelineEntries().subscribe({
      next: (data) => this.finish(() => {
        this.timelineEntries.set(data);
        this.timelineForm = this.emptyTimelineEntry();
      }),
      error: (e) => this.fail(e)
    });
  }

  uploadHomeImages(): void {
    if (!this.homeFiles.length) return;
    const form = new FormData();
    this.homeFiles.forEach((file) => form.append('photos', file));
    this.run(this.api.uploadHomeImages(form), 'Homepage photo upload complete.', (result) => {
      this.success.set(`${result.uploaded} uploaded${result.rejected ? ` · ${result.rejected} rejected` : ''}.`);
      this.homeFiles = [];
      this.loadHomeImages();
    });
  }

  archiveHomeImage(image: AdminHomeImage): void {
    if (window.confirm('Archive this homepage photo?')) {
      this.run(this.api.archiveHomeImage(image.id), 'Homepage photo archived.', () => this.loadHomeImages());
    }
  }

  loadHomeImages(): void {
    this.api.homeImages().subscribe({ next: (data) => this.finish(() => this.homeImages.set(data)), error: (e) => this.fail(e) });
  }

  loadFeedback(page: number): void {
    this.feedbackPage = page;
    this.api.feedback(this.feedbackType, page).subscribe({
      next: (data) => this.finish(() => {
        this.feedback.set(data.items);
        this.feedbackPages = data.totalPages;
      }),
      error: (e) => this.fail(e)
    });
  }

  changeFeedbackStatus(item: AdminFeedback, status: AdminFeedbackStatus): void {
    this.run(this.api.updateFeedbackStatus(item.id, status), 'Feedback status updated.', () => this.loadFeedback(this.feedbackPage));
  }

  changeReviewStatus(item: AdminFeedback, status: 'APPROVED' | 'REJECTED'): void {
    this.run(this.api.updateReviewStatus(item.id, status), 'Review moderation updated.', () => this.loadFeedback(this.feedbackPage));
  }

  archiveGroups(): ArchiveGroup[] {
    const data = this.archiveData();
    if (!data) return [];
    return [
      { label: 'Notices', items: data.notices },
      { label: 'Albums', items: data.albums },
      { label: 'Gallery photos', items: data.images },
      { label: 'Fee rows', items: data.fees },
      { label: 'Facilities', items: data.facilities },
      { label: 'Leadership', items: data.leadership },
      { label: 'Homepage photos', items: data.homeHeroImages },
      { label: 'Timeline & events', items: data.timelineEntries }
    ];
  }

  restoreItem(type: string, id: number): void {
    this.run(this.api.restore(type, id), 'Item restored to the website.', () => {
      this.api.archive().subscribe({ next: (data) => this.archiveData.set(data), error: (e) => this.fail(e) });
    });
  }

  changePassword(): void {
    this.run(this.api.changePassword(this.currentPassword, this.newPassword, this.confirmPassword), 'Password changed.', () => {
      this.currentPassword = '';
      this.newPassword = '';
      this.confirmPassword = '';
    });
  }

  onFiles(event: Event, field: 'notice' | 'album' | 'facility' | 'leader' | 'home'): void {
    const input = event.target as HTMLInputElement;
    const files = Array.from(input.files || []);
    if (field === 'notice') this.noticeFile = files[0] || null;
    if (field === 'album') this.albumFiles = files;
    if (field === 'facility') this.facilityFiles = files;
    if (field === 'leader') this.leaderPhoto = files[0] || null;
    if (field === 'home') this.homeFiles = files;
  }

  private run<T>(request: import('rxjs').Observable<T>, message: string, after?: (result: T) => void): void {
    this.loading.set(true);
    this.error.set('');
    this.success.set('');
    request.subscribe({
      next: (result) => {
        this.loading.set(false);
        this.success.set(message);
        after?.(result);
      },
      error: (e) => this.fail(e)
    });
  }

  private finish(action: () => void): void {
    action();
    this.loading.set(false);
    this.error.set('');
  }

  private fail(error: unknown): void {
    this.loading.set(false);
    this.error.set(this.errorMessage(error));
  }

  private errorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const payload = error.error as { message?: string } | string | null;
      if (typeof payload === 'object' && payload?.message) return payload.message;
      if (typeof payload === 'string' && payload.trim() && !payload.trim().startsWith('<')) return payload;
      if (error.status === 401) return 'Your session has expired. Please sign in again.';
    }
    return 'The request could not be completed. Please try again.';
  }

  private emptyNotice(): AdminNotice {
    return { id: 0, title: '', content: '', noticeDate: new Date().toISOString().slice(0, 10), attachmentUrl: null, attachmentName: null };
  }

  private emptyAlbum(): AdminAlbum {
    return { id: 0, title: '', description: '', category: 'Campus', coverUrl: null };
  }

  private emptyFacility(): AdminFacility {
    return { id: 0, name: '', description: '', sortOrder: 0, photos: [] };
  }

  private emptyFee(): AdminFee {
    return { id: 0, className: '', admissionFee: 0, tuitionFee: 0, otherFee: 0, sortOrder: 0 };
  }

  private emptyLeader(): AdminLeader {
    return { id: 0, name: '', title: '', message: '', sortOrder: 0, photoUrl: null };
  }

  private emptyTimelineEntry(): AdminTimelineEntry {
    return {
      id: 0,
      date: new Date().toISOString().slice(0, 10),
      type: 'MILESTONE',
      title: '',
      description: ''
    };
  }
}
