package org.dev.documindai.chat;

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
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatIntegrationTests {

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
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        chatTurnCitationRepository.deleteAll();
        chatTurnRepository.deleteAll();
        chatSessionRepository.deleteAll();
        documentChunkRepository.deleteAll();
        knowledgeDocumentRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void shouldAnswerQuestionWithGroundedCitationsAndPersistSession() throws Exception {
        String adminToken = loginToken("chatadmin", "chatadmin@example.com", Role.ADMIN);
        String userToken = loginToken("chatuser", "chatuser@example.com", Role.USER);

        uploadDocument(
                adminToken,
                "Leave Policy 2026",
                "LEAVE_POLICY",
                "leave-policy.txt",
                "Employees receive 18 annual leave days. Carry forward is limited to 5 days."
        );

        MvcResult askResult = mockMvc.perform(post("/api/v1/chat/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .content("""
                                {
                                  "question": "How many annual leave days do employees receive?",
                                  "topK": 3
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.grounded", is(true)))
                .andExpect(jsonPath("$.data.answer", not(emptyOrNullString())))
                .andExpect(jsonPath("$.data.answer").value(org.hamcrest.Matchers.containsString("18 annual leave days")))
                .andExpect(jsonPath("$.data.totalCitations", greaterThanOrEqualTo(1)))
                .andReturn();

        JsonNode askPayload = objectMapper.readTree(askResult.getResponse().getContentAsString());
        String sessionId = askPayload.path("data").path("sessionId").toString().replace("\"", "");

        mockMvc.perform(get("/api/v1/chat/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].turnCount", is(1)));

        mockMvc.perform(get("/api/v1/chat/sessions/{sessionId}", sessionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.turnCount", is(1)))
                .andExpect(jsonPath("$.data.turns", hasSize(1)))
                .andExpect(jsonPath("$.data.turns[0].totalCitations", greaterThanOrEqualTo(1)));
    }

    @Test
    void shouldAppendTurnsToExistingSessionAndEnforceOwnership() throws Exception {
        String adminToken = loginToken("owneradmin", "owneradmin@example.com", Role.ADMIN);
        String userToken = loginToken("owneruser", "owneruser@example.com", Role.USER);
        String otherUserToken = loginToken("otheruser", "otheruser@example.com", Role.USER);

        uploadDocument(
                adminToken,
                "Runbook",
                "TECHNICAL_RUNBOOK",
                "runbook.txt",
                "Restart the application service if the health endpoint returns DOWN for more than 5 minutes."
        );

        MvcResult firstAsk = mockMvc.perform(post("/api/v1/chat/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .content("""
                                {
                                  "question": "When should the application service be restarted?"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();

        String sessionId = objectMapper.readTree(firstAsk.getResponse().getContentAsString())
                .path("data")
                .path("sessionId")
                .toString().replace("\"", "");

        mockMvc.perform(post("/api/v1/chat/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .content("""
                                {
                                  "question": "For how long should the endpoint stay DOWN first?",
                                  "sessionId": "%s"
                                }
                                """.formatted(sessionId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sessionId", is(sessionId)));

        mockMvc.perform(get("/api/v1/chat/sessions/{sessionId}", sessionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.turnCount", is(2)))
                .andExpect(jsonPath("$.data.turns", hasSize(2)));

        mockMvc.perform(get("/api/v1/chat/sessions/{sessionId}", sessionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherUserToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("RESOURCE_NOT_FOUND")));
    }

    @Test
    void shouldReturnUngroundedAnswerWhenNoContextExists() throws Exception {
        String userToken = loginToken("emptyuser", "emptyuser@example.com", Role.USER);

        mockMvc.perform(post("/api/v1/chat/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .content("""
                                {
                                  "question": "What is the cafeteria lunch menu today?"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.grounded", is(false)))
                .andExpect(jsonPath("$.data.totalCitations", is(0)));
    }

    @Test
    void shouldRequireAuthenticationForChat() throws Exception {
        mockMvc.perform(post("/api/v1/chat/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "question": "leave policy"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code", is("UNAUTHORIZED")));
    }

    @Test
    void shouldReturnUngroundedAnswerForLowRelevanceQuestionEvenWhenDocumentsExist() throws Exception {
        String adminToken = loginToken("irrelevantadmin", "irrelevantadmin@example.com", Role.ADMIN);
        String userToken = loginToken("irrelevantuser", "irrelevantuser@example.com", Role.USER);

        uploadDocument(
                adminToken,
                "Technical Runbook",
                "TECHNICAL_RUNBOOK",
                "runbook.txt",
                "Restart the application service if the health endpoint returns DOWN for more than 5 minutes."
        );

        mockMvc.perform(post("/api/v1/chat/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .content("""
                                {
                                  "question": "What desserts are served in the cafeteria today?"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.grounded", is(false)))
                .andExpect(jsonPath("$.data.totalCitations", is(0)));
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
}



