package com.leevonks.vulndemo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class VulnDemoApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthEndpointReturnsOk() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.publication").value("Koneksi.id"));
    }

    @Test
    void homePageRendersEditorialMagazine() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));

        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Koneksi.id")))
                .andExpect(content().string(not(containsString("NovaCorp"))));
    }

    @Test
    void welcomePageGreetsVisitor() throws Exception {
        mockMvc.perform(get("/welcome").param("name", "Alice"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Welcome, Alice!")))
                .andExpect(content().string(containsString("Koneksi.id")));
    }

    @Test
    void listUsersReturnsSeededDirectory() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("alice"))
                .andExpect(jsonPath("$[*].username", hasItem("admin")));
    }

    @Test
    void searchUsersFindsSeededUser() throws Exception {
        mockMvc.perform(get("/api/users/search").param("username", "alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("alice"));
    }

    @Test
    void filesListAndReadReturnDocs() throws Exception {
        mockMvc.perform(get("/api/files/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItem("hello.txt")))
                .andExpect(jsonPath("$", hasItem("laporan-latensi-nusantara-2026.txt")));

        mockMvc.perform(get("/api/files/read").param("name", "hello.txt"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hello from springboot-vuln-demo!")));
    }

    @Test
    void announcementsEndpointReturnsSeededNotices() throws Exception {
        mockMvc.perform(get("/api/announcements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").isNotEmpty());
    }

    @Test
    void loginAuthenticatesValidUser() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"alice123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.user.username").value("alice"));
    }
}
