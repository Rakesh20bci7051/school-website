export interface ContentResponse {
  content: Record<string, string>;
}

export interface Notice {
  id: number;
  title: string;
  content: string;
  noticeDate: string;
  attachmentUrl: string | null;
  attachmentName: string | null;
}

export interface Facility {
  id: number;
  name: string;
  description: string | null;
  photos: string[];
}

export interface LeadershipMessage {
  id: number;
  name: string;
  title: string;
  message: string;
  photoUrl: string | null;
}

export interface SchoolTimelineEntry {
  id: number;
  date: string;
  type: 'MILESTONE' | 'EVENT';
  title: string;
  description: string;
}

export interface Fee {
  id: number;
  className: string;
  admissionFee: number;
  tuitionFee: number;
  otherFee: number;
}

export interface Album {
  id: number;
  title: string;
  description: string | null;
  coverUrl: string | null;
  category: string;
}

export interface GalleryImage {
  id: number;
  fileUrl: string;
  caption: string | null;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  totalPages: number;
  totalElements: number;
  first: boolean;
  last: boolean;
}

export interface HomeResponse {
  content: Record<string, string>;
  campusPhotos: string[];
  notices: Notice[];
  facilities: Facility[];
  featuredAlbums: Album[];
}

export interface AboutResponse extends ContentResponse {
  leadershipMessages: LeadershipMessage[];
  timelineEntries?: SchoolTimelineEntry[];
}

export interface AdmissionsResponse extends ContentResponse {
  fees: Fee[];
}

export interface AlbumDetailResponse {
  album: Album;
  images: PageResponse<GalleryImage>;
}

export interface FeedbackReview {
  name: string;
  message: string;
  rating: number | null;
  createdAt: string;
}

export interface FeedbackResponse {
  reviews: FeedbackReview[];
}

export type FeedbackType = 'SUGGESTION' | 'COMPLAINT' | 'REVIEW';

export interface FeedbackRequest {
  type: FeedbackType;
  name: string;
  email: string;
  message: string;
  rating: number | null;
  website: string;
}

export interface MessageResponse {
  message: string;
}

export interface CsrfResponse {
  headerName: string;
  token: string;
}
