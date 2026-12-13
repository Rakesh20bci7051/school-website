package com.school.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * Daily database backup.
 *  - postgres: uses pg_dump   (must be installed on the server)
 *  - mysql:    uses mysqldump (must be installed on the server)
 *  - h2:       SCRIPT TO ... (dev profile)
 * Uploaded files live in app.upload-dir; include that folder in your server/file backups.
 */
@Service
public class BackupService {
    private static final Logger log = LoggerFactory.getLogger(BackupService.class);

    private final JdbcTemplate jdbc;
    private final String url, user, pass, type;
    private final Path dir;
    private final int retentionDays;
    private final boolean enabled;

    public BackupService(JdbcTemplate jdbc,
                         @Value("${spring.datasource.url}") String url,
                         @Value("${spring.datasource.username:}") String user,
                         @Value("${spring.datasource.password:}") String pass,
                         @Value("${app.backup.type}") String type,
                         @Value("${app.backup.dir}") String dir,
                         @Value("${app.backup.retention-days}") int retentionDays,
                         @Value("${app.backup.enabled}") boolean enabled) {
        this.jdbc = jdbc;
        this.url = url;
        this.user = user;
        this.pass = pass;
        this.type = type.toLowerCase();
        this.dir = Paths.get(dir).toAbsolutePath().normalize();
        this.retentionDays = retentionDays;
        this.enabled = enabled;
    }

    @Scheduled(cron = "${app.backup.cron}")
    public void scheduledBackup() {
        if (!enabled) return;
        try {
            Path f = runBackup();
            log.info("Database backup written to {}", f);
            deleteOldBackups();
        } catch (Exception e) {
            log.error("Database backup failed", e);
        }
    }

    public synchronized Path runBackup() throws Exception {
        Files.createDirectories(dir);
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        switch (type) {
            case "h2": {
                Path f = dir.resolve("school-" + stamp + ".zip");
                jdbc.execute("SCRIPT TO '" + f.toString().replace("'", "''") + "' COMPRESSION ZIP");
                return f;
            }
            case "postgres": {
                URI u = URI.create(url.substring(5));
                Path f = dir.resolve("school-" + stamp + ".dump");
                ProcessBuilder pb = new ProcessBuilder("pg_dump",
                        "-h", u.getHost(), "-p", String.valueOf(u.getPort() > 0 ? u.getPort() : 5432),
                        "-U", user, "-d", u.getPath().substring(1), "-F", "c", "-f", f.toString());
                pb.environment().put("PGPASSWORD", pass);
                run(pb);
                return f;
            }
            case "mysql": {
                URI u = URI.create(url.substring(5));
                Path f = dir.resolve("school-" + stamp + ".sql");
                ProcessBuilder pb = new ProcessBuilder("mysqldump",
                        "-h", u.getHost(), "-P", String.valueOf(u.getPort() > 0 ? u.getPort() : 3306),
                        "-u", user, "--single-transaction", "--result-file=" + f, u.getPath().substring(1));
                pb.environment().put("MYSQL_PWD", pass);
                run(pb);
                return f;
            }
            default:
                throw new IllegalStateException("Unknown app.backup.type: " + type);
        }
    }

    private void run(ProcessBuilder pb) throws Exception {
        pb.redirectErrorStream(true);
        Process p = pb.start();
        String output = new String(p.getInputStream().readAllBytes());
        if (!p.waitFor(10, TimeUnit.MINUTES)) {
            p.destroyForcibly();
            throw new IllegalStateException("Backup timed out");
        }
        if (p.exitValue() != 0) throw new IllegalStateException("Backup command failed: " + output);
    }

    private void deleteOldBackups() throws Exception {
        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        try (Stream<Path> s = Files.list(dir)) {
            List<Path> old = s.filter(p -> p.getFileName().toString().startsWith("school-"))
                    .filter(p -> {
                        try { return Files.getLastModifiedTime(p).toInstant().isBefore(cutoff); }
                        catch (Exception e) { return false; }
                    }).toList();
            for (Path p : old) Files.deleteIfExists(p);
        }
    }
}
