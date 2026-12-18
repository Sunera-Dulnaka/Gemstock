package com.gemstock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import com.fasterxml.jackson.databind.JsonNode;

class StoneApiTest extends ApiTestSupport {

    @Test
    void createdStoneComesBackByCodeWithEveryDetail() throws Exception {
        String token = newSeller();
        createStone(token, "bs 0012", "blue-sapphire", "3.25", "4500");

        mvc.perform(get("/api/stones/lookup").param("code", "BS0012").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("BS0012"))
                .andExpect(jsonPath("$.gemName").value("Blue Sapphire"))
                .andExpect(jsonPath("$.color").value("Royal Blue"))
                .andExpect(jsonPath("$.weightCt").value(3.25))
                .andExpect(jsonPath("$.clarity").value("EYE_CLEAN"))
                .andExpect(jsonPath("$.originName").value("Sri Lanka"))
                .andExpect(jsonPath("$.certified").value(true))
                .andExpect(jsonPath("$.price").value(4500))
                .andExpect(jsonPath("$.pricePerCarat").value(1384.62))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));
    }

    @Test
    void lookupForgivesCaseSpacesAndSeparators() throws Exception {
        String token = newSeller();
        createStone(token, "RB-0001", "ruby", "1.2", "9000");
        for (String typed : new String[] {"rb-0001", " RB-0001 ", "RB0001", "rb 0001", "RB/0001", "Rb.0001"}) {
            mvc.perform(get("/api/stones/lookup").param("code", typed).header("Authorization", token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("RB-0001"));
        }
        mvc.perform(get("/api/stones/lookup").param("code", "RB-9999").header("Authorization", token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No stone with code RB-9999"));
    }

    @Test
    void sellersNeverSeeEachOthersStones() throws Exception {
        String alice = newSeller();
        String bob = newSeller();
        JsonNode stone = createStone(alice, "BS-1", "blue-sapphire", "2", "100");

        mvc.perform(get("/api/stones/lookup").param("code", "BS-1").header("Authorization", bob)).andExpect(status().isNotFound());
        mvc.perform(get("/api/stones/{id}", stone.get("id").asLong()).header("Authorization", bob))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/stones/{id}", stone.get("id").asLong()).header("Authorization", bob))
                .andExpect(status().isNotFound());
        // Bob can use the same code for his own stone.
        createStone(bob, "BS-1", "blue-sapphire", "1", "50");
    }

    @Test
    void duplicateCodeIsRejectedForTheSameSeller() throws Exception {
        String token = newSeller();
        createStone(token, "SP-1", "spinel", "1", "100");
        mvc.perform(post("/api/stones").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(stoneJson("sp-1", "spinel", "2", "200")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("You already have a stone with code SP-1"));
    }

    @Test
    void invalidInputIsExplainedInPlainWords() throws Exception {
        String token = newSeller();
        mvc.perform(post("/api/stones").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(stoneJson("X1", "blue-sapphire", "0", "100")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.weightCt").value("Weight must be more than 0 ct"));
        mvc.perform(post("/api/stones").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(stoneJson("X1", "unobtainium", "1", "100")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/stones").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(stoneJson("bad code!", "ruby", "1", "100")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void otherGemNeedsAName() throws Exception {
        String token = newSeller();
        mvc.perform(post("/api/stones").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(stoneJson("O-1", "other", "1", "100")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Please type the name of the gemstone"));
    }

    @Test
    void statusCanMoveBetweenAvailablePendingAndSold() throws Exception {
        String token = newSeller();
        long id = createStone(token, "MS-1", "moonstone", "5", "800").get("id").asLong();

        mvc.perform(patch("/api/stones/{id}/status", id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"PENDING\"}"))
                .andExpect(jsonPath("$.status").value("PENDING"));
        mvc.perform(patch("/api/stones/{id}/status", id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"SOLD\",\"soldPrice\":750}"))
                .andExpect(jsonPath("$.status").value("SOLD"))
                .andExpect(jsonPath("$.soldPrice").value(750))
                .andExpect(jsonPath("$.soldAt").isNotEmpty());
        mvc.perform(patch("/api/stones/{id}/status", id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"AVAILABLE\"}"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.soldPrice").doesNotExist());
    }

    @Test
    void filtersNarrowTheInventory() throws Exception {
        String token = newSeller();
        createStone(token, "BS-1", "blue-sapphire", "1.5", "1000");
        createStone(token, "BS-2", "blue-sapphire", "3.0", "5000");
        createStone(token, "RB-1", "ruby", "2.0", "8000");

        mvc.perform(get("/api/stones").header("Authorization", token).param("gemType", "blue-sapphire"))
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.totals.carats").value(4.5))
                .andExpect(jsonPath("$.totals.value").value(6000));
        mvc.perform(get("/api/stones").header("Authorization", token).param("minWeight", "2"))
                .andExpect(jsonPath("$.totalItems").value(2));
        mvc.perform(get("/api/stones").header("Authorization", token)
                        .param("minWeight", "2").param("gemType", "blue-sapphire"))
                .andExpect(jsonPath("$.items[0].code").value("BS-2"));
        mvc.perform(get("/api/stones").header("Authorization", token).param("sort", "price_desc"))
                .andExpect(jsonPath("$.items[0].code").value("RB-1"));
        mvc.perform(get("/api/stones").header("Authorization", token).param("q", "rb"))
                .andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get("/api/stones").header("Authorization", token).param("certified", "false"))
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void suggestAndNextCodeHelpTyping() throws Exception {
        String token = newSeller();
        createStone(token, "BS-0001", "blue-sapphire", "1", "100");
        createStone(token, "BS-0002", "blue-sapphire", "1", "100");
        createStone(token, "RB-0001", "ruby", "1", "100");

        mvc.perform(get("/api/stones/suggest").header("Authorization", token).param("prefix", "bs"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].code").value("BS-0001"));
        mvc.perform(get("/api/stones/next-code").header("Authorization", token).param("gemType", "blue-sapphire"))
                .andExpect(jsonPath("$.code").value("BS-0003"));
        mvc.perform(get("/api/stones/next-code").header("Authorization", token).param("gemType", "spinel"))
                .andExpect(jsonPath("$.code").value("SP-0001"));
    }

    @Test
    void updateKeepsCodesUnique() throws Exception {
        String token = newSeller();
        long id = createStone(token, "A-1", "ruby", "1", "100").get("id").asLong();
        createStone(token, "A-2", "ruby", "1", "100");
        mvc.perform(put("/api/stones/{id}", id).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(stoneJson("A-2", "ruby", "1", "100")))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/stones/{id}", id).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(stoneJson("A-1", "ruby", "1.75", "250")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightCt").value(1.75))
                .andExpect(jsonPath("$.price").value(250));
    }

    @Test
    void photoAndCertificateUploadsAreStoredAndServed() throws Exception {
        String token = newSeller();
        long id = createStone(token, "EM-1", "emerald", "1", "100").get("id").asLong();
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n', 0, 0, 0, 13};

        mvc.perform(multipart("/api/stones/{id}/photo", id).file(new MockMultipartFile("file", "stone.png", "image/png", png))
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPhoto").value(true));
        mvc.perform(get("/api/stones/{id}/photo", id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(png));

        byte[] pdf = "%PDF-1.4 test".getBytes();
        mvc.perform(multipart("/api/stones/{id}/certificate", id)
                        .file(new MockMultipartFile("file", "GRS report.pdf", "application/octet-stream", pdf))
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasCertificate").value(true))
                .andExpect(jsonPath("$.certificateName").value("GRS report.pdf"))
                .andExpect(jsonPath("$.certificateType").value("application/pdf"));
        mvc.perform(get("/api/stones/{id}/certificate", id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attachment")));

        mvc.perform(multipart("/api/stones/{id}/photo", id)
                        .file(new MockMultipartFile("file", "virus.exe", "application/x-msdownload",
                                new byte[] {'M', 'Z', (byte) 0x90, 0, 3, 0}))
                        .header("Authorization", token))
                .andExpect(status().isBadRequest());

        String other = newSeller();
        mvc.perform(get("/api/stones/{id}/photo", id).header("Authorization", other)).andExpect(status().isNotFound());
    }

    @Test
    void uploadsAreCheckedByTheirContentNotTheirName() throws Exception {
        String token = newSeller();
        long id = createStone(token, "SP-1", "spinel", "1", "100").get("id").asLong();

        // Random bytes called a PDF are refused.
        mvc.perform(multipart("/api/stones/{id}/certificate", id)
                        .file(new MockMultipartFile("file", "report.pdf", "application/pdf", new byte[] {1, 2, 3, 4}))
                        .header("Authorization", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("PDF")));

        // A real PNG saved as .img (as some cameras do) is accepted as a PNG.
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n', 0, 0, 0, 13};
        mvc.perform(multipart("/api/stones/{id}/photo", id)
                        .file(new MockMultipartFile("file", "IMG_0042.img", "application/octet-stream", png))
                        .header("Authorization", token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/stones/{id}/photo", id).header("Authorization", token))
                .andExpect(content().contentType("image/png"));

        // A PDF is a fine certificate but not a stone photo.
        mvc.perform(multipart("/api/stones/{id}/photo", id)
                        .file(new MockMultipartFile("file", "photo.jpg", "image/jpeg", "%PDF-1.7".getBytes()))
                        .header("Authorization", token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void turningCertificateOffRemovesTheFile() throws Exception {
        String token = newSeller();
        long id = createStone(token, "C-1", "ruby", "1", "100").get("id").asLong();
        mvc.perform(multipart("/api/stones/{id}/certificate", id)
                .file(new MockMultipartFile("file", "c.jpg", "image/jpeg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}))
                .header("Authorization", token))
                .andExpect(jsonPath("$.hasCertificate").value(true));
        String body = stoneJson("C-1", "ruby", "1", "100").replace("\"certified\":true", "\"certified\":false");
        mvc.perform(put("/api/stones/{id}", id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.certified").value(false))
                .andExpect(jsonPath("$.hasCertificate").value(false))
                .andExpect(jsonPath("$.certLab").doesNotExist());
    }

    @Test
    void csvExportListsStonesSafely() throws Exception {
        String token = newSeller();
        createStone(token, "BS-1", "blue-sapphire", "1.5", "1000");
        String csv = mvc.perform(get("/api/stones/export.csv").header("Authorization", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(csv).startsWith("code,gem,color,weight_ct");
        assertThat(csv).contains("BS-1,Blue Sapphire,Royal Blue,1.5,1,Oval,EYE_CLEAN,LK,Unheated,,yes,GRS,GRS-1,1000,1000,USD,AVAILABLE");
    }

    @Test
    void deleteRemovesTheStone() throws Exception {
        String token = newSeller();
        long id = createStone(token, "Z-1", "zircon", "1", "100").get("id").asLong();
        mvc.perform(delete("/api/stones/{id}", id).header("Authorization", token)).andExpect(status().isNoContent());
        mvc.perform(get("/api/stones/{id}", id).header("Authorization", token)).andExpect(status().isNotFound());
    }
}
