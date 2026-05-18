package com.yashtony.vaultline;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yashtony.vaultline.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AccountControllerTest {

    @Autowired MockMvc      mvc;
    @Autowired ObjectMapper json;

    @Test
    void listMyAccounts_requiresAuth() throws Exception {
        mvc.perform(get("/api/accounts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listMyAccounts_returnsTheSeededCheckingAccount() throws Exception {
        String token = registerAndGetToken("acct@example.com", "Acct User");

        mvc.perform(get("/api/accounts").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].accountType").value("CHECKING"))
                .andExpect(jsonPath("$[0].currency").value("USD"))
                .andExpect(jsonPath("$[0].balance").value(1000.00));
    }

    @Test
    void getAccount_otherUsersAccountReturnsForbidden() throws Exception {
        String aliceToken = registerAndGetToken("alice2@example.com", "Alice");
        String bobToken   = registerAndGetToken("bob2@example.com",   "Bob");

        String aliceAccount = mvc.perform(get("/api/accounts").header("Authorization", "Bearer " + aliceToken))
                .andReturn().getResponse().getContentAsString();
        JsonNode tree = json.readTree(aliceAccount);
        String aliceAccountNumber = tree.get(0).get("accountNumber").asText();

        mvc.perform(get("/api/accounts/" + aliceAccountNumber)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void unknownAccountReturnsNotFound() throws Exception {
        String token = registerAndGetToken("nf@example.com", "Not Found");
        mvc.perform(get("/api/accounts/VL99999999999999")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    private String registerAndGetToken(String email, String name) throws Exception {
        var body = new RegisterRequest(email, "secretPass123", name);
        String resp = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(resp).get("accessToken").asText();
    }
}
