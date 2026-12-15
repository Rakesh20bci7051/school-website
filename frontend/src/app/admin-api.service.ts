import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, switchMap } from 'rxjs';
import {
  AdminAlbum,
  AdminArchive,
  AdminContentResponse,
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
  AdminPage,
  AdminReviewStatus,
  AdminSession,
  AdminTimelineEntry,
  UploadResponse
} from './admin-api.models';
import { CsrfResponse, MessageResponse } from './site-api.models';

@Injectable({ providedIn: 'root' })
export class AdminApiService {
  private readonly baseUrl = '/api/admin';

  constructor(private readonly http: HttpClient) {}

  session(): Observable<AdminSession> {
    return this.http.get<AdminSession>(`${this.baseUrl}/session`);
  }

  login(username: string, password: string): Observable<string> {
    return this.csrf().pipe(switchMap(({ headerName, token }) => {
      const body = new URLSearchParams({ username, password });
      return this.http.post('/admin/login', body.toString(), {
        headers: new HttpHeaders({
          [headerName]: token,
          'Content-Type': 'application/x-www-form-urlencoded',
          'X-Requested-With': 'XMLHttpRequest'
        }),
        responseType: 'text'
      });
    }));
  }

  logout(): Observable<string> {
    return this.withCsrf((headers) => this.http.post('/admin/logout', '', {
      headers,
      responseType: 'text'
    }));
  }

  dashboard(): Observable<AdminDashboard> {
    return this.http.get<AdminDashboard>(`${this.baseUrl}/dashboard`);
  }

  content(): Observable<AdminContentResponse> {
    return this.http.get<AdminContentResponse>(`${this.baseUrl}/content`);
  }

  saveContent(values: Record<string, string>): Observable<MessageResponse> {
    return this.mutate('PUT', '/content', { values });
  }

  changePassword(currentPassword: string, newPassword: string, confirmPassword: string): Observable<MessageResponse> {
    return this.mutate('POST', '/password', { currentPassword, newPassword, confirmPassword });
  }

  notices(page = 0): Observable<AdminPage<AdminNotice>> {
    return this.http.get<AdminPage<AdminNotice>>(`${this.baseUrl}/notices`, { params: this.pageParams(page) });
  }

  saveNotice(form: FormData): Observable<AdminNotice> {
    return this.mutate('POST', '/notices', form);
  }

  archiveNotice(id: number): Observable<MessageResponse> {
    return this.mutate('DELETE', `/notices/${id}`);
  }

  albums(page = 0): Observable<AdminPage<AdminAlbum>> {
    return this.http.get<AdminPage<AdminAlbum>>(`${this.baseUrl}/albums`, { params: this.pageParams(page) });
  }

  saveAlbum(album: Partial<AdminAlbum>): Observable<AdminAlbum> {
    return this.mutate('POST', '/albums', this.withoutEmptyId(album));
  }

  archiveAlbum(id: number): Observable<MessageResponse> {
    return this.mutate('DELETE', `/albums/${id}`);
  }

  albumImages(id: number, page = 0): Observable<AdminPage<AdminGalleryImage>> {
    const params = this.pageParams(page);
    return this.http.get<AdminPage<AdminGalleryImage>>(`${this.baseUrl}/albums/${id}/images`, { params });
  }

  uploadAlbumImages(id: number, form: FormData): Observable<UploadResponse> {
    return this.mutate('POST', `/albums/${id}/images`, form);
  }

  archiveAlbumImage(id: number): Observable<MessageResponse> {
    return this.mutate('DELETE', `/albums/images/${id}`);
  }

  facilities(): Observable<AdminFacility[]> {
    return this.http.get<AdminFacility[]>(`${this.baseUrl}/facilities`);
  }

  saveFacility(facility: Partial<AdminFacility>): Observable<AdminFacility> {
    return this.mutate('POST', '/facilities', this.withoutEmptyId(facility));
  }

  uploadFacilityPhotos(id: number, form: FormData): Observable<UploadResponse> {
    return this.mutate('POST', `/facilities/${id}/photos`, form);
  }

  removeFacilityPhoto(id: number, photoPath: string): Observable<MessageResponse> {
    return this.mutate('DELETE', `/facilities/${id}/photos`, null, new HttpParams().set('photoPath', photoPath));
  }

  archiveFacility(id: number): Observable<MessageResponse> {
    return this.mutate('DELETE', `/facilities/${id}`);
  }

  fees(): Observable<AdminFee[]> {
    return this.http.get<AdminFee[]>(`${this.baseUrl}/fees`);
  }

  saveFee(fee: Partial<AdminFee>): Observable<AdminFee> {
    return this.mutate('POST', '/fees', this.withoutEmptyId(fee));
  }

  archiveFee(id: number): Observable<MessageResponse> {
    return this.mutate('DELETE', `/fees/${id}`);
  }

  leadership(): Observable<AdminLeader[]> {
    return this.http.get<AdminLeader[]>(`${this.baseUrl}/leadership`);
  }

  saveLeader(leader: Partial<AdminLeader>): Observable<AdminLeader> {
    return this.mutate('POST', '/leadership', this.withoutEmptyId(leader));
  }

  uploadLeaderPhoto(id: number, form: FormData): Observable<AdminLeader> {
    return this.mutate('POST', `/leadership/${id}/photo`, form);
  }

  archiveLeader(id: number): Observable<MessageResponse> {
    return this.mutate('DELETE', `/leadership/${id}`);
  }

  timelineEntries(): Observable<AdminTimelineEntry[]> {
    return this.http.get<AdminTimelineEntry[]>(`${this.baseUrl}/timeline`);
  }

  saveTimelineEntry(entry: Partial<AdminTimelineEntry>): Observable<AdminTimelineEntry> {
    return this.mutate('POST', '/timeline', this.withoutEmptyId(entry));
  }

  archiveTimelineEntry(id: number): Observable<MessageResponse> {
    return this.mutate('DELETE', `/timeline/${id}`);
  }

  homeImages(): Observable<AdminHomeImage[]> {
    return this.http.get<AdminHomeImage[]>(`${this.baseUrl}/home-background`);
  }

  uploadHomeImages(form: FormData): Observable<UploadResponse> {
    return this.mutate('POST', '/home-background', form);
  }

  archiveHomeImage(id: number): Observable<MessageResponse> {
    return this.mutate('DELETE', `/home-background/${id}`);
  }

  feedback(type: AdminFeedbackType | '', page = 0): Observable<AdminPage<AdminFeedback>> {
    let params = this.pageParams(page);
    if (type) params = params.set('type', type);
    return this.http.get<AdminPage<AdminFeedback>>(`${this.baseUrl}/feedback`, { params });
  }

  updateFeedbackStatus(id: number, value: AdminFeedbackStatus): Observable<AdminFeedback> {
    return this.mutate('POST', `/feedback/${id}/status`, { value });
  }

  updateReviewStatus(id: number, value: Exclude<AdminReviewStatus, 'NOT_APPLICABLE'>): Observable<AdminFeedback> {
    return this.mutate('POST', `/feedback/${id}/review`, { value });
  }

  archive(): Observable<AdminArchive> {
    return this.http.get<AdminArchive>(`${this.baseUrl}/archive`);
  }

  restore(type: string, id: number): Observable<MessageResponse> {
    return this.mutate('POST', `/archive/${type}/${id}/restore`);
  }

  private pageParams(page: number): HttpParams {
    return new HttpParams().set('page', page);
  }

  private withoutEmptyId<T extends { id?: number }>(value: T): Partial<T> {
    if (value.id) return value;
    const body = { ...value };
    delete body.id;
    return body;
  }

  private csrf(): Observable<CsrfResponse> {
    return this.http.get<CsrfResponse>('/api/public/csrf');
  }

  private mutate<T>(method: string, path: string, body?: unknown, params?: HttpParams): Observable<T> {
    return this.withCsrf((headers) => this.http.request<T>(method, `${this.baseUrl}${path}`, {
      body,
      headers,
      params
    }));
  }

  private withCsrf<T>(request: (headers: HttpHeaders) => Observable<T>): Observable<T> {
    return this.csrf().pipe(switchMap(({ headerName, token }) =>
      request(new HttpHeaders().set(headerName, token))
    ));
  }
}
