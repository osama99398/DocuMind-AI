package org.dev.documindai.retrieval;

import org.dev.documindai.document.DocumentChunkRepository;
import org.dev.documindai.document.KnowledgeDocumentRepository;
import org.dev.documindai.user.Role;
import org.dev.documindai.user.UserAccount;
import org.dev.documindai.user.UserRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SearchIntegrationTests {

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
    void shouldReturnRelevantChunksForSemanticSearch() throws Exception {
        String adminToken = loginToken("searchadmin", "searchadmin@example.com", Role.ADMIN);
        String userToken = loginToken("searchuser", "searchuser@example.com", Role.USER);

        uploadDocument(
                adminToken,
                "Leave Policy 2026",
                "LEAVE_POLICY",
                "leave-policy.txt",
                "Employees receive 18 annual leave days. Carry forward is limited to 5 days."
        );
        uploadDocument(
                adminToken,
                "Runbook",
                "TECHNICAL_RUNBOOK",
                "runbook.txt",
                "Restart the application service if the health endpoint returns DOWN for more than 5 minutes."
        );

        mockMvc.perform(get("/api/v1/search")
                        .param("query", "annual leave days for employees")
                        .param("topK", "3")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalMatches", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.matches[0].documentTitle", is("Leave Policy 2026")))
                .andExpect(jsonPath("$.data.matches[0].similarityScore").isNumber());
    }

    @Test
    void shouldFilterSearchByCategory() throws Exception {
        String adminToken = loginToken("filteradmin", "filteradmin@example.com", Role.ADMIN);
        String userToken = loginToken("filteruser", "filteruser@example.com", Role.USER);

        uploadDocument(
                adminToken,
                "Employee Handbook",
                "EMPLOYEE_HANDBOOK",
                "handbook.txt",
                "Employees should submit travel reimbursement within 30 days."
        );
        uploadDocument(
                adminToken,
                "Product Notes",
                "PRODUCT_DOCUMENTATION",
                "product.txt",
                "Reimbursement settings can be configured in the admin panel."
        );

        mockMvc.perform(get("/api/v1/search")
                        .param("query", "reimbursement")
                        .param("category", "EMPLOYEE_HANDBOOK")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalMatches", is(1)))
                .andExpect(jsonPath("$.data.matches[0].category", is("EMPLOYEE_HANDBOOK")));
    }

    @Test
    void shouldRequireAuthenticationForSearch() throws Exception {
        mockMvc.perform(get("/api/v1/search")
                        .param("query", "leave policy"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code", is("UNAUTHORIZED")));
    }

    @Test
    void shouldReturnNoMatchesForLowRelevanceQuery() throws Exception {
        String adminToken = loginToken("lowreladmin", "lowreladmin@example.com", Role.ADMIN);
        String userToken = loginToken("lowreluser", "lowreluser@example.com", Role.USER);

        uploadDocument(
                adminToken,
                "Runbook",
                "TECHNICAL_RUNBOOK",
                "runbook.txt",
                "Restart the application service if the health endpoint returns DOWN for more than 5 minutes."
        );

        mockMvc.perform(get("/api/v1/search")
                        .param("query", "cafeteria lunch menu")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalMatches", is(0)))
                .andExpect(jsonPath("$.data.matches.length()", is(0)));
    }

    @Test
    void shouldValidateSearchRequestParameters() throws Exception {
        String userToken = loginToken("validationuser", "validationuser@example.com", Role.USER);

        mockMvc.perform(get("/api/v1/search")
                        .param("query", "hi")
                        .param("topK", "25")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("VALIDATION_ERROR")));
    }

    @Test
    void shouldRequireReindexBeforeSearchingLegacyIndexedDocuments() throws Exception {
        String adminToken = loginToken("legacyadmin", "legacyadmin@example.com", Role.ADMIN);
        String userToken = loginToken("legacyuser", "legacyuser@example.com", Role.USER);

        String documentId = uploadDocumentAndReturnId(
                adminToken,
                "Legacy Travel Policy",
                "EMPLOYEE_HANDBOOK",
                "travel-policy.txt",
                "Employees should submit travel reimbursement within 30 days."
        );

        markDocumentAsLegacyIndexed(UUID.fromString(documentId));

        mockMvc.perform(get("/api/v1/search")
                        .param("query", "travel reimbursement")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalMatches", is(0)));

        mockMvc.perform(post("/api/v1/documents/{id}/reindex", documentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reindexRequired", is(false)));

        mockMvc.perform(get("/api/v1/search")
                        .param("query", "travel reimbursement")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalMatches", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.matches[0].documentTitle", is("Legacy Travel Policy")));
    }

    private String loginToken(String username, String email, Role role) throws Exception {
        UserAccount user = new UserAccount(username, email, passwordEncoder.encode("Password123"), role, true);
        userRepository.save(user);

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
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

    private void uploadDocument(String adminToken, String title, String category, String filename, String content) throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                filename,
                MediaType.TEXT_PLAIN_VALUE,
                content.getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/documents")
                        .file(file)
                        .param("title", title)
                        .param("category", category)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    private String uploadDocumentAndReturnId(String adminToken, String title, String category, String filename, String content) throws Exception {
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
        org.dev.documindai.document.KnowledgeDocument document = knowledgeDocumentRepository.findById(documentId).orElseThrow();
        document.markIndexed(document.getExtractedTextLength(), document.getChunkCount(), "legacy-hashing-256", 256);
        knowledgeDocumentRepository.save(document);

        java.util.List<org.dev.documindai.document.DocumentChunk> chunks = documentChunkRepository.findAllByDocumentIdOrderByChunkIndexAsc(documentId);
        chunks.forEach(chunk -> chunk.setEmbedding("legacy-hashing-256", chunk.getEmbeddingVector()));
        documentChunkRepository.saveAll(chunks);
    }
}


