package com.gemstock;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class StatsAndSpeechApiTest extends ApiTestSupport {

    @Test
    void statsSumTheSellersInventoryAndSales() throws Exception {
        String token = newSeller();
        createStone(token, "BS-1", "blue-sapphire", "1.5", "2000");      // cost 1000
        createStone(token, "BS-2", "blue-sapphire", "2.5", "3000");      // cost 1000
        long ruby = createStone(token, "RB-1", "ruby", "1", "5000").get("id").asLong();
        long pending = createStone(token, "RB-2", "ruby", "2", "4000").get("id").asLong();

        mvc.perform(patch("/api/stones/{id}/status", ruby).header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"SOLD\",\"soldPrice\":4800}"));
        mvc.perform(patch("/api/stones/{id}/status", pending).header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"PENDING\"}"));

        mvc.perform(get("/api/stats").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStones").value(4))
                .andExpect(jsonPath("$.available").value(2))
                .andExpect(jsonPath("$.pending").value(1))
                .andExpect(jsonPath("$.sold").value(1))
                .andExpect(jsonPath("$.caratsInHand").value(6.0))
                .andExpect(jsonPath("$.inventoryValue").value(9000))
                .andExpect(jsonPath("$.inventoryCost").value(3000))
                .andExpect(jsonPath("$.soldRevenue").value(4800))
                .andExpect(jsonPath("$.soldProfit").value(3800))
                .andExpect(jsonPath("$.byGem[0].gemName").value("Blue Sapphire"))
                .andExpect(jsonPath("$.byGem[0].value").value(5000))
                .andExpect(jsonPath("$.byGem[1].gemName").value("Ruby"))
                .andExpect(jsonPath("$.byGem[1].sold").value(1))
                .andExpect(jsonPath("$.salesByMonth.length()").value(6))
                .andExpect(jsonPath("$.salesByMonth[5].stones").value(1))
                .andExpect(jsonPath("$.recentSales[0].code").value("RB-1"));
    }

    @Test
    void speechTextReadsLikeASeller() throws Exception {
        String token = newSeller();
        long id = createStone(token, "BS-12", "blue-sapphire", "3.25", "4500").get("id").asLong();
        mvc.perform(get("/api/stones/{id}/speech-text", id).header("Authorization", token))
                .andExpect(jsonPath("$.text").value("Stone B S 1 2. Blue Sapphire, Royal Blue. 3.25 carats, oval. "
                        + "Eye clean. Origin Sri Lanka. Unheated. Certified by GRS. Price 4,500 US Dollars."));
    }

    @Test
    void voiceIsOffWithoutAnApiKey() throws Exception {
        mvc.perform(get("/api/features")).andExpect(jsonPath("$.voice").value(false));
        String token = newSeller();
        long id = createStone(token, "BS-13", "blue-sapphire", "1", "1").get("id").asLong();
        mvc.perform(get("/api/stones/{id}/speech", id).header("Authorization", token))
                .andExpect(status().isServiceUnavailable());
    }
}
