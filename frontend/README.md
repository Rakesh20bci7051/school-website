# Angular frontend

This optional Angular application provides the public school website and a protected admin workspace. It uses the same Spring Boot backend, database, and uploads as the existing Thymeleaf pages; the legacy public routes and `/admin` remain available.

## Development

Start Spring Boot on port 8080, then run:

```bash
npm install
npm start
```

Open `http://localhost:4200/app/` for the public website or `http://localhost:4200/app/#/admin/login` for the Angular admin workspace. The dev server proxies `/api`, `/admin`, and `/uploads` to Spring Boot. Sign in with the configured admin account.

The admin workspace covers editable page content, notices and attachments, gallery albums and photos, facilities and photos, fees, leadership profiles, homepage photos, feedback and review moderation, archive/restore, and password changes. `/api/admin/**` routes require the existing administrator session and CSRF protection.

## Production

Run `npm run build:server` to build the app into Spring's `static/app` resources. Then package or run Spring Boot and open `/app`. The Angular app uses hash-based routes so it can share the server with the legacy site.
