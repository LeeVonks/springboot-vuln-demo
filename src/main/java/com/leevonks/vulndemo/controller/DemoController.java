package com.leevonks.vulndemo.controller;

import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Intentionally vulnerable Spring Boot controller for DevSecOps (PT AI SAST + AI Remediation) testing.
 */
@RestController
public class DemoController {

    private final JdbcTemplate jdbcTemplate;

    public DemoController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "app", "springboot-vuln-demo");
    }

    /**
     * Intentional Vulnerability #1: SQL Injection (CWE-89, High)
     * Example: /api/users/search?username=alice
     */
    @GetMapping("/api/users/search")
    public List<Map<String, Object>> searchUsers(@RequestParam String username) {
        String sql = "SELECT id, username, email, role FROM users WHERE username = '" + username + "'";
        return jdbcTemplate.queryForList(sql);
    }

    /**
     * Intentional Vulnerability #2: OS Command Injection (CWE-78, High)
     * Example: /api/tools/ping?host=127.0.0.1
     */
    @GetMapping(value = "/api/tools/ping", produces = MediaType.TEXT_PLAIN_VALUE)
    public String pingHost(@RequestParam String host) throws IOException, InterruptedException {
        Process process = Runtime.getRuntime().exec(new String[]{"sh", "-c", "ping -c 1 " + host});
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String output = reader.lines().collect(Collectors.joining("\n"));
            process.waitFor();
            return output;
        }
    }

    /**
     * Intentional Vulnerability #3: Path Traversal / Arbitrary File Read (CWE-22, High)
     * Example: /api/files/read?name=hello.txt
     */
    @GetMapping(value = "/api/files/read", produces = MediaType.TEXT_PLAIN_VALUE)
    public String readDoc(@RequestParam String name) throws IOException {
        Path filePath = Path.of("docs", name);
        return Files.readString(filePath, StandardCharsets.UTF_8);
    }

    /**
     * Intentional Vulnerability #4: Reflected XSS (CWE-79, Medium)
     * Example: /welcome?name=Rossi
     */
    @GetMapping(value = "/welcome", produces = MediaType.TEXT_HTML_VALUE)
    public String welcome(@RequestParam(defaultValue = "Guest") String name) {
        return "<!DOCTYPE html><html><head><meta charset='utf-8'><title>Welcome</title></head>"
                + "<body><h1>Welcome, " + name + "!</h1>"
                + "<p>Spring Boot DevSecOps Test App</p>"
                + "<ul>"
                + "<li><a href='/api/health'>/api/health</a></li>"
                + "<li><a href='/api/users/search?username=alice'>/api/users/search?username=alice</a></li>"
                + "<li><a href='/api/tools/ping?host=127.0.0.1'>/api/tools/ping?host=127.0.0.1</a></li>"
                + "<li><a href='/api/files/read?name=hello.txt'>/api/files/read?name=hello.txt</a></li>"
                + "</ul></body></html>";
    }
}
