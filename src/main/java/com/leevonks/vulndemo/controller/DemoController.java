package com.leevonks.vulndemo.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Intentionally vulnerable Spring Boot controller for Koneksi.id
 * (DevSecOps PT AI SAST + AI Remediation testing).
 */
@RestController
public class DemoController {

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final JdbcTemplate jdbcTemplate;

    public DemoController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of(
                "status", "ok",
                "app", "springboot-vuln-demo",
                "publication", "Koneksi.id"
        );
    }

    @GetMapping("/api/users")
    public List<Map<String, Object>> listUsers() {
        return jdbcTemplate.queryForList(
                "SELECT id, username, full_name, email, department, role FROM users ORDER BY id");
    }

    /**
     * Intentional Vulnerability #1: SQL Injection (CWE-89, High)
     * Example: /api/users/search?username=alice
     */
    @GetMapping("/api/users/search")
    public ResponseEntity<?> searchUsers(@RequestParam String username) {
        String sql = "SELECT id, username, full_name, email, department, role FROM users WHERE username = '"
                + username + "'";
        try {
            return ResponseEntity.ok(jdbcTemplate.queryForList(sql));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Intentional Vulnerability #5: Auth Bypass via SQL Injection (CWE-89, High)
     * & Plaintext Password Storage (CWE-256)
     */
    @PostMapping("/api/auth/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> payload) {
        String username = payload.getOrDefault("username", "");
        String password = payload.getOrDefault("password", "");
        String sql = "SELECT id, username, full_name, email, department, role FROM users WHERE username = '"
                + username + "' AND password = '" + password + "'";
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
            if (!rows.isEmpty()) {
                return ResponseEntity.ok(Map.of(
                        "authenticated", true,
                        "user", rows.get(0)
                ));
            }
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "authenticated", false,
                    "error", "Nama pengguna atau kata sandi tidak sesuai"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "authenticated", false,
                    "error", e.getMessage()
            ));
        }
    }

    /**
     * Intentional Vulnerability #2: OS Command Injection (CWE-78, High)
     * Example: /api/tools/ping?host=127.0.0.1
     */
    @GetMapping(value = "/api/tools/ping", produces = MediaType.TEXT_PLAIN_VALUE)
    public String pingHost(@RequestParam String host) throws IOException, InterruptedException {
        Process process = Runtime.getRuntime().exec(new String[]{"sh", "-c", "ping -c 1 " + host});
        String stdout = readStream(process.getInputStream());
        String stderr = readStream(process.getErrorStream());
        process.waitFor();
        if (stderr.isBlank()) {
            return stdout;
        }
        return stdout.isBlank() ? stderr : stdout + "\n" + stderr;
    }

    @GetMapping("/api/files/list")
    public List<String> listDocs() throws IOException {
        Path docsDir = Path.of("docs");
        if (!Files.isDirectory(docsDir)) {
            return Collections.emptyList();
        }
        try (Stream<Path> paths = Files.list(docsDir)) {
            return paths
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .sorted()
                    .collect(Collectors.toList());
        }
    }

    /**
     * Intentional Vulnerability #3: Path Traversal / Arbitrary File Read (CWE-22, High)
     * Example: /api/files/read?name=hello.txt
     */
    @GetMapping(value = "/api/files/read", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> readDoc(@RequestParam String name) {
        try {
            Path filePath = Path.of("docs", name);
            return ResponseEntity.ok(Files.readString(filePath, StandardCharsets.UTF_8));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Error reading file: " + e.getMessage());
        }
    }

    @GetMapping("/api/announcements")
    public List<Map<String, Object>> listAnnouncements() {
        return jdbcTemplate.queryForList(
                "SELECT id, title, author, body, created_at FROM announcements ORDER BY id DESC");
    }

    /**
     * Intentional Vulnerability #6: Stored XSS (CWE-79, Medium)
     * Stores unsanitized HTML/content rendered directly in the announcements feed.
     */
    @PostMapping("/api/announcements")
    public ResponseEntity<Map<String, String>> createAnnouncement(@RequestBody Map<String, String> payload) {
        String title = payload.getOrDefault("title", "").trim();
        String author = payload.getOrDefault("author", "").trim();
        String body = payload.getOrDefault("body", "");
        if (title.isEmpty() || body.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Judul dan isi catatan wajib diisi"));
        }
        if (author.isEmpty()) {
            author = "Pembaca";
        }
        String createdAt = ZonedDateTime.now(ZoneOffset.UTC).format(TIMESTAMP_FORMAT);
        jdbcTemplate.update(
                "INSERT INTO announcements (title, author, body, created_at) VALUES (?, ?, ?, ?)",
                title, author, body, createdAt
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("status", "created"));
    }

    /**
     * Intentional Vulnerability #4: Reflected XSS (CWE-79, Medium)
     * Example: /welcome?name=Rossi
     */
    @GetMapping(value = "/welcome", produces = MediaType.TEXT_HTML_VALUE)
    public String welcome(@RequestParam(defaultValue = "Guest") String name) {
        return "<!DOCTYPE html>"
                + "<html lang='id'>"
                + "<head>"
                + "<meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1'>"
                + "<title>Kartu Pembaca — Koneksi.id</title>"
                + "<link rel='stylesheet' href='/css/style.css'>"
                + "</head>"
                + "<body>"
                + "<header class='masthead'>"
                + "<div class='container masthead-top'>"
                + "<span class='mono-meta'>Edisi No. 48 &middot; Jakarta &middot; 17 Desember 2026</span>"
                + "<a class='text-action' href='/'>Kembali ke Halaman Utama &rarr;</a>"
                + "</div>"
                + "<div class='container masthead-center'>"
                + "<a class='wordmark' href='/'>Koneksi.id</a>"
                + "<p class='tagline'>Jurnal Infrastruktur Digital, Keamanan &amp; Rekayasa Sistem</p>"
                + "</div>"
                + "<nav class='masthead-nav' aria-label='Navigasi Utama'>"
                + "<div class='container nav-row'>"
                + "<a class='nav-link' href='/#beranda'>Beranda</a>"
                + "<a class='nav-link' href='/#penulis'>Redaksi &amp; Penulis</a>"
                + "<a class='nav-link' href='/#arsip'>Arsip Whitepaper</a>"
                + "<a class='nav-link' href='/#lab'>Lab Jaringan</a>"
                + "<a class='nav-link active' href='/welcome'>Kartu Pembaca</a>"
                + "</div>"
                + "</nav>"
                + "</header>"
                + "<main class='container page-body'>"
                + "<section class='welcome-editorial-grid'>"
                + "<article class='reader-pass'>"
                + "<div class='kicker'>EDISI PEMBACA &middot; KARTU ANGGOTA</div>"
                + "<h1 class='editorial-headline'>Welcome, " + name + "!</h1>"
                + "<p class='deck'>Kartu pembaca digital Anda aktif untuk mengakses arsip riset infrastruktur, laporan latensi regional, serta catatan redaksi mingguan Koneksi.id.</p>"
                + "<div class='pass-meta'>"
                + "<div><span class='meta-label'>Keanggotaan</span><strong>Pembaca Terdaftar</strong></div>"
                + "<div><span class='meta-label'>Edisi Aktif</span><strong>No. 48 / Des 2026</strong></div>"
                + "<div><span class='meta-label'>Publikasi</span><strong>koneksi.id</strong></div>"
                + "</div>"
                + "</article>"
                + "<aside class='welcome-form-col'>"
                + "<h2 class='section-title'>Personalisasi Kartu Pembaca</h2>"
                + "<p class='body-copy'>Masukkan nama pembaca atau kontributor untuk mencetak ulang kartu sambutan edisi digital.</p>"
                + "<form action='/welcome' method='get' class='editorial-form'>"
                + "<label class='field-label' for='visitorName'>Nama Pembaca</label>"
                + "<input id='visitorName' name='name' type='text' class='input-line' placeholder='mis. Alice Pratama'>"
                + "<div class='form-actions'>"
                + "<button type='submit' class='btn-ink'>Cetak Kartu</button>"
                + "<a class='btn-outline' href='/'>Ke Beranda</a>"
                + "</div>"
                + "</form>"
                + "</aside>"
                + "</section>"
                + "</main>"
                + "<footer class='site-footer'>"
                + "<div class='container footer-inner'>"
                + "<span>&copy; 2026 Koneksi.id &middot; PT Media Jaringan Nusantara &middot; Jakarta</span>"
                + "<span class='mono-meta'>ISSN 2985-4120</span>"
                + "</div>"
                + "</footer>"
                + "</body>"
                + "</html>";
    }

    private String readStream(InputStream stream) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            return reader.lines().collect(Collectors.joining("\n"));
        }
    }
}
