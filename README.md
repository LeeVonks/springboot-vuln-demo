# Spring Boot DevSecOps & AI Remediation Demo — Koneksi.id

Java 17 + Spring Boot 3 (Maven) web application styled as an editorial technology publication (**Koneksi.id** — *Jurnal Infrastruktur Digital, Keamanan & Rekayasa Sistem*) with intentional vulnerabilities for testing PT Application Inspector (SAST), DAST, and Agentic AI Remediation (`universal-devsecops`).

## Publication Features
- **Beranda (`http://localhost:8088/`)**: Editorial front page, Nusantara backbone topology figure, and interactive *Surat Pembaca & Catatan Redaksi* feed.
- **Redaksi & Penulis (`#penulis`)**: Editorial desk directory and contributor search.
- **Arsip Whitepaper (`#arsip`)**: Longform technical brief reader backed by `docs/`.
- **Lab Jaringan (`#lab`)**: Public ICMP host reachability utility.
- **Kartu Pembaca (`/welcome`)**: Personalized reader pass generator.
- **Masuk Pembaca**: Reader & contributor sign-in modal (demo credentials: `alice` / `alice123`).
- **Hidden Payload Drawer**: Press `Shift + ?` (when outside text inputs) or `Ctrl + Shift + L` anywhere to open a discreet audit drawer with sample test payloads.

## Intentional Vulnerabilities
1. **SQL Injection — Contributor Search (`CWE-89`, High)** — `GET /api/users/search?username=alice`
2. **SQL Injection Auth Bypass & Plaintext Passwords (`CWE-89` / `CWE-256`, High)** — `POST /api/auth/login`
3. **OS Command Injection (`CWE-78`, High)** — `GET /api/tools/ping?host=127.0.0.1`
4. **Path Traversal (`CWE-22`, High)** — `GET /api/files/read?name=hello.txt`
5. **Reflected XSS (`CWE-79`, Medium)** — `GET /welcome?name=Guest`
6. **Stored XSS (`CWE-79`, Medium)** — `POST /api/announcements` rendered unescaped via `innerHTML`

## Run Locally
```bash
mvn spring-boot:run
```

Or using Docker (if Java 17 / Maven is not installed locally):
```bash
docker run --rm -it \
  -p 8088:8088 \
  -v "$PWD":/app \
  -v "$HOME/.m2":/root/.m2 \
  -w /app \
  maven:3.9-eclipse-temurin-17 \
  mvn spring-boot:run
```

App runs on `http://localhost:8088/` (health check: `http://localhost:8088/api/health`).
