package com.example.eshop.controller;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.example.eshop.entity.Role;
import com.example.eshop.entity.User;
import com.example.eshop.repository.UserRepository;
import com.example.eshop.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("AuthController Integration Tests")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Login with valid credentials returns token (ApiResponse<AuthResponse>)")
    void loginWithValidCredentials_returnsToken() throws Exception {
        User user = User.builder()
                .username("john")
                .email("john@test.com")
                .password(passwordEncoder.encode("pwd123"))
                .firstName("John")
                .lastName("Doe")
                .role(Role.ROLE_USER)
                .enabled(true)
                .build();
        userRepository.save(user);

        Map<String, String> payload = Map.of(
                "username", "john",
                "password", "pwd123"
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isString())
                .andExpect(jsonPath("$.data.username").value("john"));
    }

    @Test
    @DisplayName("Login with invalid credentials returns 401")
    void loginWithInvalidCredentials_returnsUnauthorized() throws Exception {
        Map<String, String> payload = Map.of(
                "username", "nouser",
                "password", "bad"
        );

        var mvcResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isUnauthorized())
                .andReturn();

        String content = mvcResult.getResponse().getContentAsString().trim();
        if (content.isEmpty()) {
            return;
        }

        JsonNode root = objectMapper.readTree(content);

        if (root.has("success")) {
            assertFalse(root.get("success").asBoolean(), "expected success=false on error response");
            assertTrue(root.has("message") || root.has("errors") || root.has("fieldErrors"),
                    "expected message or errors in error response");
            return;
        }

        if (root.has("message")) {
            String msg = root.get("message").asText();
            assertNotNull(msg);
            assertFalse(msg.isBlank(), "expected non-empty message");
            return;
        }

        if (root.has("errors") || root.has("fieldErrors")) {
            JsonNode errors = root.has("errors") ? root.get("errors") : root.get("fieldErrors");
            assertTrue(errors.size() > 0, "expected at least one error entry");
            return;
        }

        fail("Unexpected error payload: " + content);
    }

    @Test
    @DisplayName("Register creates user and returns token (ApiResponse<AuthResponse>)")
    void registerCreatesUserAndReturnsToken() throws Exception {
        Map<String, String> payload = Map.of(
                "username", "newuser",
                "email", "newuser@test.com",
                "password", "pass123",
                "firstName", "New",
                "lastName", "User"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isString())
                .andExpect(jsonPath("$.data.username").value("newuser"));

        boolean exists = userRepository.findByUsername("newuser").isPresent();
        assertTrue(exists);
    }

    @Test
    @DisplayName("Register validation error returns 400 and Validation message")
    void registerValidationError_returnsBadRequest() throws Exception {
        Map<String, Object> invalid = Map.of();

        var mvcResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andReturn();

        String content = mvcResult.getResponse().getContentAsString().trim();
        if (content.isEmpty()) {
            fail("Expected error body for 400, but body was empty");
        }

        JsonNode root = objectMapper.readTree(content);
        if (root.has("success")) {
            assertFalse(root.get("success").asBoolean());
            assertTrue(root.has("message") && root.get("message").asText().toLowerCase().contains("validation"),
                    "Expected validation message");
        } else if (root.has("errors") || root.has("fieldErrors")) {
            assertTrue(root.has("errors") || root.has("fieldErrors"));
        } else if (root.has("message")) {
            assertTrue(root.get("message").asText().toLowerCase().contains("validation"));
        } else {
            fail("Unexpected error payload for 400: " + content);
        }
    }
}