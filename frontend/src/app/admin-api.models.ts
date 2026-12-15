import { PageResponse } from './site-api.models';

export interface AdminSession {
  username: string;
}

export interface AdminDashboard {
  newFeedback: number;
  pendingReviews: number;
  recentNotices: AdminNotice[];
}

export interface AdminContentItem {
  key: string;
  label: string;
  value: string;
}

export interface AdminContentResponse {
  items: AdminContentItem[];
}

export interface AdminNotice {
  id: number;
  title: string;
  content: string;
  noticeDate: string;
  attachmentUrl: string | null;
  attachmentName: string | null;
}

export interface AdminAlbum {
  id: number;
  title: string;
  description: string | null;
  category: string;
  coverUrl: string | null;
}

export interface AdminGalleryImage {
  id: number;
  fileUrl: string;
  caption: string | null;
}

export interface AdminFacility {
  id: number;
  name: string;
  description: string | null;
  sortOrder: number;
  photos: string[];
}

export interface AdminFee {
  id: number;
  className: string;
  admissionFee: number;
  tuitionFee: number;
  otherFee: number;
  sortOrder: number;
}

export interface AdminLeader {
  id: number;
  name: string;
  title: string;
  message: string;
  sortOrder: number;
  photoUrl: string | null;
}

export type AdminTimelineType = 'MILESTONE' | 'EVENT';

export interface AdminTimelineEntry {
  id: number;
  date: string;
  type: AdminTimelineType;
  title: string;
  description: string;
}

export interface AdminHomeImage {
  id: number;
  imageUrl: string;
}

export type AdminFeedbackType = 'SUGGESTION' | 'COMPLAINT' | 'REVIEW';
export type AdminFeedbackStatus = 'NEW' | 'READ' | 'RESOLVED';
export type AdminReviewStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'NOT_APPLICABLE';

export interface AdminFeedback {
  id: number;
  type: AdminFeedbackType;
  name: string;
  email: string;
  message: string;
  rating: number | null;
  status: AdminFeedbackStatus;
  reviewStatus: AdminReviewStatus;
  createdAt: string;
}

export interface ArchivedItem {
  type: string;
  id: number;
  title: string;
  detail: string | null;
  imageUrl: string | null;
}

export interface AdminArchive {
  notices: ArchivedItem[];
  albums: ArchivedItem[];
  images: ArchivedItem[];
  fees: ArchivedItem[];
  facilities: ArchivedItem[];
  leadership: ArchivedItem[];
  homeHeroImages: ArchivedItem[];
  timelineEntries: ArchivedItem[];
}

export interface UploadResponse {
  uploaded: number;
  rejected: number;
}

export type AdminPage<T> = PageResponse<T>;
