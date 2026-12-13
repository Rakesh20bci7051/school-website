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
| Entities (8 tables) | `model/` |
| Public pages | `PublicController`, `FeedbackController`, `templates/*.html` |
| Admin panel | `Admin*Controller`, `templates/admin/*.html` |
| Security (BCrypt, CSRF, one admin) | `config/SecurityConfig` |
| Upload validation + image compression | `service/FileStorageService` |
| Spam protection | honeypot field + `service/RateLimiter` (3 per 10 min per IP, see `application.properties`) |
| Daily backup (02:00) | `service/BackupService` |
| Soft delete | `model/Archivable` + Admin > Archive |

## Settings (`application.properties`)
- `app.upload-dir` where PDFs and photos are stored (default `./uploads`)
- `app.backup.dir`, `app.backup.cron`, `app.backup.retention-days`
- `app.feedback.max-per-window`, `app.feedback.window-minutes`

## Production notes
- Serve over HTTPS (reverse proxy such as Nginx). The `prod` profile sets secure session cookies.
- Backups: `pg_dump` / `mysqldump` must be installed on the server. Also back up the `uploads/` folder, which is not part of the database dump.
- To add a real CAPTCHA later (e.g. Cloudflare Turnstile), verify the token in `FeedbackController.submit` before saving.
