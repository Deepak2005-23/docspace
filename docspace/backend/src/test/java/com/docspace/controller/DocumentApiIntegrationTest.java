package com.docspace.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end test of the REST API (controller + security + service + JPA)
 * using an in-memory H2 database. Verifies that permissions are enforced on the BACKEND.
 */
@SpringBootTest
@AutoConfigureMockMvc
class DocumentApiIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;

    // ------------------------------------------------------------- auth

    @Test
    void register_login_andMe_work() throws Exception {
        String email = uniqueEmail("auth");
        String token = register("Auth User", email);

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"email\":\"%s\",\"password\":\"secret123\"}", email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void login_withWrongPassword_returns401() throws Exception {
        String email = uniqueEmail("wrongpw");
        register("User", email);

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"email\":\"%s\",\"password\":\"nope-nope\"}", email)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void register_withDuplicateEmail_returns409_andInvalidEmail_returns400() throws Exception {
        String email = uniqueEmail("dup");
        register("First", email);

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"name\":\"Second\",\"email\":\"%s\",\"password\":\"secret123\"}", email)))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"email\":\"not-an-email\",\"password\":\"secret123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void documentsApi_withoutToken_returns401() throws Exception {
        mvc.perform(get("/api/documents")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------- CRUD + permissions

    @Test
    void fullFlow_crud_sharing_andPermissionChecks() throws Exception {
        String deepak = register("Deepak", uniqueEmail("deepak"));
        String ajayEmail = uniqueEmail("ajay");
        String ajay = register("Ajay", ajayEmail);
        String stranger = register("Stranger", uniqueEmail("stranger"));

        // Deepak creates a document
        long id = createDocument(deepak, "Java Notes", "Java is a programming language");

        // Owner can read it; a stranger gets 403
        mvc.perform(authed(get("/api/documents/" + id), deepak))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java Notes"))
                .andExpect(jsonPath("$.role").value("OWNER"));
        mvc.perform(authed(get("/api/documents/" + id), stranger)).andExpect(status().isForbidden());

        // Share with Ajay as VIEW -> Ajay can read but NOT edit
        share(deepak, id, ajayEmail, "VIEW").andExpect(status().isOk());
        mvc.perform(authed(get("/api/documents/" + id), ajay))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("VIEW"));
        mvc.perform(authed(put("/api/documents/" + id), ajay)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"hacked\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(authed(put("/api/documents/" + id + "/rename"), ajay)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Hacked\"}"))
                .andExpect(status().isForbidden());

        // Upgrade to EDIT -> Ajay can edit
        share(deepak, id, ajayEmail, "EDIT").andExpect(status().isOk());
        mvc.perform(authed(put("/api/documents/" + id), ajay)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"edited by Ajay\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("edited by Ajay"))
                .andExpect(jsonPath("$.role").value("EDIT"));

        // Ajay sees it in "shared"; Deepak sees it in "mine"
        mvc.perform(authed(get("/api/documents"), ajay))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shared[0].title").value("Java Notes"))
                .andExpect(jsonPath("$.shared[0].role").value("EDIT"))
                .andExpect(jsonPath("$.mine").isEmpty());
        mvc.perform(authed(get("/api/documents").param("q", "java"), deepak))
                .andExpect(jsonPath("$.mine[0].title").value("Java Notes"));
        mvc.perform(authed(get("/api/documents").param("q", "zzz-no-match"), deepak))
                .andExpect(jsonPath("$.mine").isEmpty());

        // Editors cannot share or delete; only owner can
        share(ajay, id, uniqueEmail("nobody"), "VIEW").andExpect(status().isForbidden());
        mvc.perform(authed(delete("/api/documents/" + id), ajay)).andExpect(status().isForbidden());

        // Owner renames, then deletes -> 404 afterwards
        mvc.perform(authed(put("/api/documents/" + id + "/rename"), deepak)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Renamed\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Renamed"));
        mvc.perform(authed(delete("/api/documents/" + id), deepak)).andExpect(status().isNoContent());
        mvc.perform(authed(get("/api/documents/" + id), deepak)).andExpect(status().isNotFound());
    }

    @Test
    void share_withUnknownEmail_returns404_andWithSelf_returns400() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String owner = register("Owner", ownerEmail);
        long id = createDocument(owner, "Doc", "x");

        share(owner, id, uniqueEmail("ghost"), "VIEW").andExpect(status().isNotFound());
        share(owner, id, ownerEmail, "VIEW").andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------ upload

    @Test
    void upload_markdownFile_createsDocumentWithFormatting() throws Exception {
        String token = register("Uploader", uniqueEmail("upload"));
        MockMultipartFile file = new MockMultipartFile("file", "notes.md", "text/markdown",
                "# Heading\n\n- item one\n- item two\n".getBytes(StandardCharsets.UTF_8));

        MvcResult res = mvc.perform(authed(multipart("/api/documents/upload").file(file), token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("notes"))
                .andReturn();

        String content = mapper.readTree(res.getResponse().getContentAsString()).get("content").asText();
        assertTrue(content.contains("\"heading\""));
        assertTrue(content.contains("\"bulletList\""));
    }

    @Test
    void upload_unsupportedFileType_returns400() throws Exception {
        String token = register("Uploader2", uniqueEmail("upload2"));
        MockMultipartFile file = new MockMultipartFile("file", "report.pdf", "application/pdf", new byte[]{1, 2, 3});

        mvc.perform(authed(multipart("/api/documents/upload").file(file), token))
                .andExpect(status().isBadRequest());
    }

    // ----------------------------------------------------------- helpers

    private String register(String name, String email) throws Exception {
        MvcResult res = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"secret123\"}", name, email)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode body = mapper.readTree(res.getResponse().getContentAsString());
        return body.get("token").asText();
    }

    private long createDocument(String token, String title, String content) throws Exception {
        MvcResult res = mvc.perform(authed(post("/api/documents"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(java.util.Map.of("title", title, "content", content))))
                .andExpect(status().isCreated())
                .andReturn();
        long id = mapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        assertTrue(id > 0);
        return id;
    }

    private org.springframework.test.web.servlet.ResultActions share(String token, long docId, String email,
                                                                    String permission) throws Exception {
        return mvc.perform(authed(post("/api/documents/" + docId + "/share"), token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("{\"email\":\"%s\",\"permission\":\"%s\"}", email, permission)));
    }

    private static MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder builder, String token) {
        return builder.header("Authorization", "Bearer " + token);
    }

    private static String json(String template, Object... args) {
        return String.format(template, args);
    }

    private static String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
    }
}
