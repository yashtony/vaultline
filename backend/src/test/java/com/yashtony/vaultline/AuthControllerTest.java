package com.yashtony.vaultline;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yashtony.vaultline.dto.LoginRequest;
import com.yashtony.vaultline.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.MOCK;
import static org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc.*;

@SpringBootTest(webEnvironment = MOCK)
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthControllerTest {

    @Autowired MockMvc       mvc;
    @Autowired ObjectMapper  json;

    @Test
    void register_returnsCreatedAndTokens() throws Exception {
        var body = new RegisterRequest("yash@example.com", "secretPass123", "Yash Shah");

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void register_duplicateEmailReturnsConflict() throws Exception {
        var body = new RegisterRequest("dup@example.com", "secretPass123", "Dup User");
        mvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("EMAIL_TAKEN"));
    }

    @Test
    void register_validationFailsOnShortPassword() throws Exception {
        var body = new RegisterRequest("short@example.com", "abc", "Short Pw");
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
    }

    @Test
    void register_validationFailsOnInvalidEmail() throws Exception {
        var body = new RegisterRequest("not-an-email", "secretPass123", "Bad Email");
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_withGoodCredentialsReturnsTokens() throws Exception {
        var reg = new RegisterRequest("login@example.com", "secretPass123", "Login User");
        mvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(reg)));

        var loginBody = new LoginRequest("login@example.com", "secretPass123");
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(loginBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void login_withBadPasswordReturnsUnauthorized() throws Exception {
        var reg = new RegisterRequest("bad@example.com", "secretPass123", "Bad Login");
        mvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(reg)));

        var loginBody = new LoginRequest("bad@example.com", "WRONG-PASSWORD");
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(loginBody)))
                .andExpect(status().isUnauthorized());
    }
}
