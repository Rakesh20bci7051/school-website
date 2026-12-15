import { Routes } from '@angular/router';
import { HomePageComponent } from './pages/home-page.component';
import { InfoPageComponent } from './pages/info-page.component';
import { GalleryPageComponent } from './pages/gallery-page.component';
import { AlbumPageComponent } from './pages/album-page.component';
import { FeedbackPageComponent } from './pages/feedback-page.component';
import { adminGuard } from './admin.guard';

export const routes: Routes = [
  { path: '', component: HomePageComponent },
  { path: 'about', component: InfoPageComponent, data: { page: 'about' } },
  { path: 'admissions', component: InfoPageComponent, data: { page: 'admissions' } },
  { path: 'facilities', component: InfoPageComponent, data: { page: 'facilities' } },
  { path: 'notices', component: InfoPageComponent, data: { page: 'notices' } },
  { path: 'contact', component: InfoPageComponent, data: { page: 'contact' } },
  { path: 'gallery', component: GalleryPageComponent },
  { path: 'gallery/:id', component: AlbumPageComponent },
  { path: 'feedback', component: FeedbackPageComponent },
  {
    path: 'admin/login',
    loadComponent: () => import('./admin-login.component').then((module) => module.AdminLoginComponent)
  },
  {
    path: 'admin',
    loadComponent: () => import('./admin-shell.component').then((module) => module.AdminShellComponent),
    canActivate: [adminGuard],
    canActivateChild: [adminGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: ':section',
        loadComponent: () => import('./admin-page.component').then((module) => module.AdminPageComponent)
      }
    ]
  },
  { path: '**', redirectTo: '' }
];
