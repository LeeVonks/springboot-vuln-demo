# Spring Boot DevSecOps & AI Remediation Demo

Simple Java 17 + Spring Boot 3 (Maven) application with 4 intentional vulnerabilities for testing PT Application Inspector (SAST) + Agentic AI Remediation (`universal-devsecops`).

## Intentional Vulnerabilities
1. **SQL Injection (`CWE-89`, High)** — `GET /api/users/search?username=alice`
2. **OS Command Injection (`CWE-78`, High)** — `GET /api/tools/ping?host=127.0.0.1`
3. **Path Traversal (`CWE-22`, High)** — `GET /api/files/read?name=hello.txt`
4. **Reflected XSS (`CWE-79`, Medium)** — `GET /welcome?name=Guest`

## Run Locally
```bash
mvn spring-boot:run
```
App runs on `http://localhost:8088` (health check: `http://localhost:8088/api/health`).
