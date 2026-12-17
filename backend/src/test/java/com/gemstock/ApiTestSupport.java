package com.gemstock;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestSupport {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    /** Registers a fresh seller and returns a bearer token. */
    protected String newSeller() throws Exception {
        String email = "seller-" + UUID.randomUUID() + "@example.com";
        String body = json.writeValueAsString(Map.of(
                "name", "Test Seller", "email", email, "password", "password123", "currency", "USD"));
        String response = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(response).get("token").asText();
    }

    protected String stoneJson(String code, String gemType, String weight, String price) throws Exception {
        return json.writeValueAsString(Map.ofEntries(
                Map.entry("code", code),
                Map.entry("gemType", gemType),
                Map.entry("color", "Royal Blue"),
                Map.entry("shape", "Oval"),
                Map.entry("clarity", "EYE_CLEAN"),
                Map.entry("origin", "LK"),
                Map.entry("treatment", "Unheated"),
                Map.entry("weightCt", weight),
                Map.entry("certified", true),
                Map.entry("certLab", "GRS"),
                Map.entry("certNumber", "GRS-1"),
                Map.entry("price", price),
                Map.entry("costPrice", "1000")));
    }

    protected JsonNode createStone(String token, String code, String gemType, String weight, String price)
            throws Exception {
        String response = mvc.perform(post("/api/stones").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(stoneJson(code, gemType, weight, price)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response);
    }
}
