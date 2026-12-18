package com.gemstock;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AuthApiTest extends ApiTestSupport {

    @Test
    void registerThenLoginWithSameEmailInAnyCase() throws Exception {
        String body = json.writeValueAsString(Map.of("name", "Nimal", "email", "Nimal@Gems.LK",
                "password", "secret123", "businessName", "Nimal Gems", "currency", "LKR"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.seller.email").value("nimal@gems.lk"))
                .andExpect(jsonPath("$.seller.currency").value("LKR"));

        String login = json.writeValueAsString(Map.of("email", "NIMAL@gems.lk", "password", "secret123"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seller.name").value("Nimal"));
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        String body = json.writeValueAsString(Map.of("name", "A", "email", "dup@example.com", "password", "secret123"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void wrongPasswordGives401() throws Exception {
        String body = json.writeValueAsString(Map.of("name", "B", "email", "b@example.com", "password", "secret123"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body));
        String login = json.writeValueAsString(Map.of("email", "b@example.com", "password", "nope-nope"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Wrong email or password"));
    }

    @Test
    void shortPasswordIsExplained() throws Exception {
        String body = json.writeValueAsString(Map.of("name", "C", "email", "c@example.com", "password", "123"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.password").value("Password must be at least 8 characters"));
    }

    @Test
    void protectedEndpointsNeedAToken() throws Exception {
        mvc.perform(get("/api/stones")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void profileCanBeUpdated() throws Exception {
        String token = newSeller();
        String body = json.writeValueAsString(Map.of("name", "Kamal", "businessName", "Kamal Gems", "currency", "EUR"));
        mvc.perform(put("/api/me").header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.businessName").value("Kamal Gems"));
    }

    @Test
    void catalogIsPublicAndListsEveryCountry() throws Exception {
        mvc.perform(get("/api/catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gems[0].id").value("blue-sapphire"))
                .andExpect(jsonPath("$.topOrigins[0]").value("LK"))
                .andExpect(jsonPath("$.countries.length()").value(249));
    }
}
