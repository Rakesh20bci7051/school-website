import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, switchMap } from 'rxjs';
import {
  AboutResponse,
  AdmissionsResponse,
  Album,
  AlbumDetailResponse,
  ContentResponse,
  CsrfResponse,
  Facility,
  FeedbackRequest,
  FeedbackResponse,
  HomeResponse,
  MessageResponse,
  Notice,
  PageResponse
} from './site-api.models';

@Injectable({ providedIn: 'root' })
export class SiteApiService {
  private readonly baseUrl = '/api/public';

  constructor(private readonly http: HttpClient) {}

  home(): Observable<HomeResponse> {
    return this.http.get<HomeResponse>(`${this.baseUrl}/home`);
  }

  about(): Observable<AboutResponse> {
    return this.http.get<AboutResponse>(`${this.baseUrl}/about`);
  }

  admissions(): Observable<AdmissionsResponse> {
    return this.http.get<AdmissionsResponse>(`${this.baseUrl}/admissions`);
  }

  facilities(): Observable<Facility[]> {
    return this.http.get<Facility[]>(`${this.baseUrl}/facilities`);
  }

  notices(page: number): Observable<PageResponse<Notice>> {
    const params = new HttpParams().set('page', page);
    return this.http.get<PageResponse<Notice>>(`${this.baseUrl}/notices`, { params });
  }

  gallery(page: number, category: string): Observable<PageResponse<Album>> {
    let params = new HttpParams().set('page', page);
    if (category !== 'All') params = params.set('category', category);
    return this.http.get<PageResponse<Album>>(`${this.baseUrl}/gallery`, { params });
  }

  album(id: number, page = 0): Observable<AlbumDetailResponse> {
    const params = new HttpParams().set('page', page);
    return this.http.get<AlbumDetailResponse>(`${this.baseUrl}/gallery/${id}`, { params });
  }

  contact(): Observable<ContentResponse> {
    return this.http.get<ContentResponse>(`${this.baseUrl}/contact`);
  }

  feedback(): Observable<FeedbackResponse> {
    return this.http.get<FeedbackResponse>(`${this.baseUrl}/feedback`);
  }

  submitFeedback(request: FeedbackRequest): Observable<MessageResponse> {
    return this.http.get<CsrfResponse>(`${this.baseUrl}/csrf`).pipe(
      switchMap(({ headerName, token }) =>
        this.http.post<MessageResponse>(`${this.baseUrl}/feedback`, request, {
          headers: new HttpHeaders().set(headerName, token)
        })
      )
    );
  }
}
