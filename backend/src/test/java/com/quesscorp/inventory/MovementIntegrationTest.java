package com.quesscorp.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MovementIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MovementRepository movementRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void clearMovements() {
        movementRepository.deleteAll();
    }

    @Test
    void applicationStartsWithoutBundledMovementRecords() {
        assertThat(movementRepository.count()).isZero();
    }

    @Test
    void protectedApisRejectUnauthenticatedRequests() throws Exception {
        mockMvc.perform(get("/api/movements"))
            .andExpect(status().isForbidden());
    }

    @Test
    void loginThenUploadFilterMovementsAndReadSummary() throws Exception {
        String token = login();
        uploadSampleMovements(token);

        mockMvc.perform(get("/api/movements")
                .header("Authorization", "Bearer " + token)
                .param("search", "SKU002")
                .param("warehouse", "WH-NORTH")
                .param("movementType", "IN")
                .param("size", "5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].sku").value("SKU002"))
            .andExpect(jsonPath("$.content[0].warehouse").value("WH-NORTH"))
            .andExpect(jsonPath("$.content[0].movementType").value("IN"));

        mockMvc.perform(get("/api/movements/summary").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalMovements").value(2))
            .andExpect(jsonPath("$.totalInQuantity").value(155))
            .andExpect(jsonPath("$.totalOutQuantity").value(40))
            .andExpect(jsonPath("$.netQuantity").value(115));
    }

    @Test
    void uploadRequiresAuthentication() throws Exception {
        MockMultipartFile file = sampleFile();

        mockMvc.perform(multipart("/api/movements/import").file(file))
            .andExpect(status().isForbidden());
    }

    private String login() throws Exception {
        String body = """
            {"username":"admin","password":"admin123"}
            """;

        String response = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        JsonNode json = objectMapper.readTree(response);
        return json.get("token").asText();
    }

    private void uploadSampleMovements(String token) throws Exception {
        mockMvc.perform(multipart("/api/movements/import")
                .file(sampleFile())
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.importedRecords").value(2))
            .andExpect(jsonPath("$.summary.totalMovements").value(2));
    }

    private MockMultipartFile sampleFile() {
        String body = """
            [
              {
                "id": "mv00001",
                "timestamp": "2026-04-20T02:30:28.883Z",
                "sku": "SKU002",
                "movementType": "IN",
                "quantity": 155,
                "warehouse": "WH-NORTH"
              },
              {
                "id": "mv00002",
                "timestamp": "2026-04-21T02:30:28.883Z",
                "sku": "SKU002",
                "movementType": "OUT",
                "quantity": 40,
                "warehouse": "WH-NORTH"
              }
            ]
            """;
        return new MockMultipartFile("file", "movements.json", MediaType.APPLICATION_JSON_VALUE, body.getBytes());
    }
}
