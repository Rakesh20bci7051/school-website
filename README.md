# School Website (Spring Boot 3 + Thymeleaf)

Public school website with a single-admin panel.

## Run locally (no database setup)
```
mvn spring-boot:run
```
Open http://localhost:8080 and the admin panel at http://localhost:8080/admin

First login: `admin` / `Admin@12345`. Change it right away under **Admin > Password**.
(Override the first-run account with env vars `ADMIN_USERNAME` / `ADMIN_PASSWORD`.)

The default `dev` profile uses a file-based H2 database in `./data`.

## Run with PostgreSQL or MySQL
Create an empty database, then:
```
export SPRING_PROFILES_ACTIVE=prod
export DB_URL=jdbc:postgresql://localhost:5432/schooldb   # or jdbc:mysql://localhost:3306/schooldb
export DB_USERNAME=...  DB_PASSWORD=...
export DB_TYPE=postgres                                    # or mysql (used by the backup job)
export ADMIN_PASSWORD='choose-a-strong-one'
mvn spring-boot:run
```
Tables are created automatically (`ddl-auto=update`). For long-term production use, switch to Flyway migrations.

## Where things are
| Area | Location |
|------|----------|
| Entities (11 tables) | `model/` |
| Public pages | `PublicController`, `FeedbackController`, `templates/*.html` |
| Admin panels | `Admin*Controller`, `templates/admin/*.html`; Angular `/app/#/admin/login` |
| Security (BCrypt, CSRF, one admin) | `config/SecurityConfig` |
| Upload validation + image compression | `service/FileStorageService` |
| Spam protection | honeypot field + `service/RateLimiter` (3 per 10 min per IP, see `application.properties`) |
| Daily backup (02:00) | `service/BackupService` |
| Soft delete | `model/Archivable` + Admin > Archive |

## Angular public site

The Angular frontend is an optional second client of the same Spring backend. The existing Thymeleaf pages and `/admin` panel remain available. Angular includes its own authenticated admin workspace at `/app/#/admin/login`.

Run the backend, then in a second terminal:
```
cd frontend
npm install
npm start
```
Open `http://localhost:4200/app/` for the public website or `http://localhost:4200/app/#/admin/login` for the Angular admin workspace. The Angular dev server proxies `/api`, `/admin`, and `/uploads` to Spring Boot on port 8080. Both admin interfaces manage the same database and uploaded files.

To package the Angular frontend with Spring Boot, run `npm run build:server` from `frontend`, then build/run the Spring application. The built frontend is served at `/app`; generated files under `src/main/resources/static/app` are ignored by Git.

Angular's public API is under `/api/public`. The authenticated `/api/admin/**` API powers content, notices, gallery, facilities, fees, leadership, timeline and events, homepage photos, feedback moderation, archive/restore, and account settings. Timeline milestones and completed events are managed in Angular Admin and displayed chronologically on the About page. Mutations use the existing session CSRF token from `GET /api/public/csrf`. Gallery requests accept a `category` filter (`Campus`, `Classrooms`, `Sports`, `Cultural`, or `Achievements`); omit it to show all albums. Uploaded images and documents remain available at `/uploads/**`.

## Settings (`application.properties`)
- `app.upload-dir` where PDFs and photos are stored (default `./uploads`)
- `app.backup.dir`, `app.backup.cron`, `app.backup.retention-days`
- `app.feedback.max-per-window`, `app.feedback.window-minutes`

## Production notes
- Serve over HTTPS (reverse proxy such as Nginx). The `prod` profile sets secure session cookies.
- Backups: `pg_dump` / `mysqldump` must be installed on the server. Also back up the `uploads/` folder, which is not part of the database dump.
- To add a real CAPTCHA later (e.g. Cloudflare Turnstile), verify the token in `FeedbackController.submit` before saving.
