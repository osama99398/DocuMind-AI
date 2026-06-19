package org.dev.documindai.document;

import org.dev.documindai.user.UserAccount;
import org.dev.documindai.user.UserRepository;
import org.dev.documindai.user.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DocumentIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private KnowledgeDocumentRepository knowledgeDocumentRepository;

    @Autowired
    private DocumentChunkRepository documentChunkRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        documentChunkRepository.deleteAll();
        knowledgeDocumentRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void adminShouldUploadListFetchAndDeleteDocument() throws Exception {
        String adminToken = registerUserAndLogin("adminuser", "admin@example.com", Role.ADMIN);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "leave-policy.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "Annual leave policy allows 18 days of leave for full-time employees. Unused leave expires at year end.".getBytes(StandardCharsets.UTF_8)
        );

        MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/documents")
                        .file(file)
                        .param("title", "Leave Policy 2026")
                        .param("category", "LEAVE_POLICY")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title", is("Leave Policy 2026")))
                .andExpect(jsonPath("$.data.status", is("INDEXED")))
                .andExpect(jsonPath("$.data.chunkCount", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.indexedEmbeddingModel", is("hashing-256")))
                .andExpect(jsonPath("$.data.indexedEmbeddingDimensions", is(256)))
                .andExpect(jsonPath("$.data.reindexRequired", is(false)))
                .andReturn();

        JsonNode uploadPayload = objectMapper.readTree(uploadResult.getResponse().getContentAsString());
        String documentId = uploadPayload.path("data").path("id").toString().replace("\"", "");

        mockMvc.perform(get("/api/v1/documents")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", is(1)));

        mockMvc.perform(get("/api/v1/documents/{id}", documentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.filename", is("leave-policy.txt")))
                .andExpect(jsonPath("$.data.reindexRequired", is(false)))
                .andExpect(jsonPath("$.data.chunks.length()", greaterThanOrEqualTo(1)));

        mockMvc.perform(delete("/api/v1/documents/{id}", documentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));

        mockMvc.perform(get("/api/v1/documents")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", is(0)));
    }

    @Test
    void nonAdminShouldBeForbiddenFromUploadingDocuments() throws Exception {
        String userToken = registerUserAndLogin("normaluser", "user@example.com", Role.USER);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "handbook.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "Employee handbook text".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/documents")
                        .file(file)
                        .param("title", "Handbook")
                        .param("category", "EMPLOYEE_HANDBOOK")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("FORBIDDEN")));
    }

    @Test
    void shouldRejectUnsupportedExtension() throws Exception {
        String adminToken = registerUserAndLogin("secondadmin", "secondadmin@example.com", Role.ADMIN);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.exe",
                MediaType.APPLICATION_OCTET_STREAM_VALUE,
                "not allowed".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/documents")
                        .file(file)
                        .param("title", "Executable")
                        .param("category", "OTHER")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("BAD_REQUEST")));
    }

    @Test
    void adminShouldReindexExistingDocumentWithoutReuploading() throws Exception {
        String adminToken = registerUserAndLogin("reindexadmin", "reindexadmin@example.com", Role.ADMIN);

        String documentId = uploadDocument(adminToken,
                "Legacy Handbook",
                "EMPLOYEE_HANDBOOK",
                "legacy-handbook.txt",
                "Travel reimbursement claims must be submitted within 30 days.");

        markDocumentAsLegacyIndexed(UUID.fromString(documentId));

        mockMvc.perform(get("/api/v1/documents/{id}", documentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reindexRequired", is(true)))
                .andExpect(jsonPath("$.data.indexedEmbeddingModel", is("legacy-hashing-256")));

        mockMvc.perform(post("/api/v1/documents/{id}/reindex", documentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("INDEXED")))
                .andExpect(jsonPath("$.data.reindexRequired", is(false)))
                .andExpect(jsonPath("$.data.indexedEmbeddingModel", is("hashing-256")))
                .andExpect(jsonPath("$.data.indexedEmbeddingDimensions", is(256)))
                .andExpect(jsonPath("$.data.chunkCount", greaterThanOrEqualTo(1)));
    }

    @Test
    void shouldRejectDuplicateDocumentUploads() throws Exception {
        String adminToken = registerUserAndLogin("duplicateadmin", "duplicateadmin@example.com", Role.ADMIN);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "policy.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "Exactly the same content for checksum testing".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/documents")
                        .file(file)
                        .param("title", "Policy One")
                        .param("category", "OTHER")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        MockMultipartFile duplicate = new MockMultipartFile(
                "file",
                "policy-copy.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "Exactly the same content for checksum testing".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/documents")
                        .file(duplicate)
                        .param("title", "Policy Two")
                        .param("category", "OTHER")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("CONFLICT")));
    }

    @Test
    void shouldRejectEmptyDocumentFile() throws Exception {
        String adminToken = registerUserAndLogin("emptyadmin", "emptyadmin@example.com", Role.ADMIN);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "empty.txt",
                MediaType.TEXT_PLAIN_VALUE,
                new byte[0]
        );

        mockMvc.perform(multipart("/api/v1/documents")
                        .file(file)
                        .param("title", "Empty File")
                        .param("category", "OTHER")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("BAD_REQUEST")));
    }

    private String registerUserAndLogin(String username, String email, Role role) throws Exception {
        UserAccount user = new UserAccount(username, email, passwordEncoder.encode("Password123"), role, true);
        userRepository.save(user);

        MvcResult loginResult = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usernameOrEmail": "%s",
                                    "password": "Password123"
                                }
                                    """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode payload = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        return payload.path("data").path("accessToken").toString().replace("\"", "");
    }

    private String uploadDocument(String adminToken, String title, String category, String filename, String content) throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                filename,
                MediaType.TEXT_PLAIN_VALUE,
                content.getBytes(StandardCharsets.UTF_8)
        );

        MvcResult result = mockMvc.perform(multipart("/api/v1/documents")
                        .file(file)
                        .param("title", title)
                        .param("category", category)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode payload = objectMapper.readTree(result.getResponse().getContentAsString());
        return payload.path("data").path("id").toString().replace("\"", "");
    }

    private void markDocumentAsLegacyIndexed(UUID documentId) {
        KnowledgeDocument document = knowledgeDocumentRepository.findById(documentId).orElseThrow();
        document.markIndexed(document.getExtractedTextLength(), document.getChunkCount(), "legacy-hashing-256", 256);
        knowledgeDocumentRepository.save(document);

        java.util.List<DocumentChunk> chunks = documentChunkRepository.findAllByDocumentIdOrderByChunkIndexAsc(documentId);
        chunks.forEach(chunk -> chunk.setEmbedding("legacy-hashing-256", chunk.getEmbeddingVector()));
        documentChunkRepository.saveAll(chunks);
    }
}

