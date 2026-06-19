package org.dev.documindai.audit;

import org.dev.documindai.chat.ChatSessionRepository;
import org.dev.documindai.chat.ChatTurnCitationRepository;
import org.dev.documindai.chat.ChatTurnRepository;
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

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditIntegrationTests {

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
    private ChatSessionRepository chatSessionRepository;

    @Autowired
    private ChatTurnRepository chatTurnRepository;

    @Autowired
    private ChatTurnCitationRepository chatTurnCitationRepository;

    @Autowired
    private AuditEventRepository auditEventRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        auditEventRepository.deleteAll();
        chatTurnCitationRepository.deleteAll();
        chatTurnRepository.deleteAll();
        chatSessionRepository.deleteAll();
        documentChunkRepository.deleteAll();
        knowledgeDocumentRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void shouldRecordAuditTrailForDocumentSearchAndChatFlows() throws Exception {
        String adminToken = loginToken("auditadmin", "auditadmin@example.com", Role.ADMIN);
        String userToken = loginToken("audituser", "audituser@example.com", Role.USER);

        uploadDocument(adminToken, "Employees receive 18 annual leave days. Carry forward is limited to 5 days.");

        mockMvc.perform(get("/api/v1/search")
                        .param("query", "annual leave days")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalMatches", greaterThanOrEqualTo(1)));

        mockMvc.perform(post("/api/v1/chat/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .content("""
                                {
                                  "question": "How many annual leave days do employees receive?"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.grounded", is(true)));

        mockMvc.perform(get("/api/v1/audit/events")
                        .param("eventType", "DOCUMENT_UPLOADED")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].actorUsername", is("auditadmin")))
                .andExpect(jsonPath("$.data[0].resourceType", is("DOCUMENT")));

        mockMvc.perform(get("/api/v1/audit/events")
                        .param("eventType", "SEARCH_EXECUTED")
                        .param("actorUsername", "audituser")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].details", containsString("query=annual leave days")));

        mockMvc.perform(get("/api/v1/audit/events")
                        .param("eventType", "CHAT_QUESTION_ASKED")
                        .param("actorUsername", "audituser")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].resourceType", is("CHAT_SESSION")))
                .andExpect(jsonPath("$.data[0].details", containsString("grounded=true")));
    }

    @Test
    void shouldRequireAdminRoleForAuditEndpoint() throws Exception {
        String userToken = loginToken("auditreader", "auditreader@example.com", Role.USER);

        mockMvc.perform(get("/api/v1/audit/events")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("FORBIDDEN")));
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

    private void uploadDocument(String adminToken, String content) throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "leave-policy.txt",
                MediaType.TEXT_PLAIN_VALUE,
                content.getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/documents")
                        .file(file)
                        .param("title", "Leave Policy 2026")
                        .param("category", "LEAVE_POLICY")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}

