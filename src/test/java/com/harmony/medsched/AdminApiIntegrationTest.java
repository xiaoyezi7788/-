package com.harmony.medsched;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void schedulingPolicyUpdateAndCompareShouldWork() throws Exception {
        String token = adminToken();

        mockMvc.perform(put("/api/admin/scheduling-policy")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" +
                                "\"initialWeight\":3," +
                                "\"returnWeight\":2" +
                                "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.initialWeight").value(3))
                .andExpect(jsonPath("$.returnWeight").value(2));

        mockMvc.perform(get("/api/admin/scheduling-policy/compare")
                        .header("Authorization", "Bearer " + token)
                        .param("initialCount", "10")
                        .param("returnCount", "6")
                        .param("steps", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.initialWeight").value(3))
                .andExpect(jsonPath("$.returnWeight").value(2))
                .andExpect(jsonPath("$.fixedSequence.length()").value(12))
                .andExpect(jsonPath("$.dynamicSequence.length()").value(12));
    }

    @Test
    void queueRangeStatsShouldReturnExpectedDays() throws Exception {
        String token = adminToken();

        mockMvc.perform(get("/api/admin/stats/queue-range")
                        .header("Authorization", "Bearer " + token)
                        .param("from", "2026-03-01")
                        .param("to", "2026-03-05"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));
    }

    @Test
    void patientAccountCrudShouldWork() throws Exception {
        String token = adminToken();

        MvcResult createResult = mockMvc.perform(post("/api/admin/patients")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"张三",
                                  "phone":"13800000001",
                                  "username":"patient_crud",
                                  "password":"abc123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("张三"))
                .andExpect(jsonPath("$.username").value("patient_crud"))
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String patientId = created.get("patientId").asText();

        mockMvc.perform(get("/api/admin/patients")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.patientId==" + patientId + ")].username").value("patient_crud"));

        mockMvc.perform(put("/api/admin/patients/{patientId}", patientId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"张三丰",
                                  "phone":"13800000002",
                                  "username":"patient2x",
                                  "password":"xyz789"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("张三丰"))
                .andExpect(jsonPath("$.phone").value("13800000002"))
                .andExpect(jsonPath("$.username").value("patient2x"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"patient2x",
                                  "password":"xyz789"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("PATIENT"))
                .andExpect(jsonPath("$.displayName").value("张三丰"));
    }

    private String adminToken() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" +
                                "\"username\":\"admin\"," +
                                "\"password\":\"123\"" +
                                "}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("token").asText();
    }
}
