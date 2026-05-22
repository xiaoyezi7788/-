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

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SchedulingFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void authShouldProtectApiButAllowStaticPage() throws Exception {
        String doctorToken = loginToken("doctor1", "123");

        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/departments"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/departments")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void patientRegisterShouldCreatePatientAccount() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "王小明",
                                  "username": "patient_new",
                                  "password": "123",
                                  "phone": "13900000001"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("PATIENT"))
                .andExpect(jsonPath("$.displayName").value("王小明"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        String token = loginToken("patient_new", "123");
        mockMvc.perform(get("/api/patient/appointments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void patientDoctorReturnVisitFlowShouldWork() throws Exception {
        String patientToken = loginToken("patient1", "123");
        String doctorToken = loginToken("doctor1", "123");
        String visitDate = "2099-01-15";

        MvcResult createAppointment = mockMvc.perform(post("/api/patient/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "doctorId": 1,
                                  "visitDate": "%s",
                                  "type": "INITIAL",
                                  "latitude": 31.231,
                                  "longitude": 121.474
                                }
                                """.formatted(visitDate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("INITIAL"))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andReturn();
        long appointmentId = readLong(createAppointment, "id");

        mockMvc.perform(post("/api/doctor/queue/call-next")
                        .header("Authorization", "Bearer " + doctorToken)
                        .param("visitDate", visitDate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(appointmentId))
                .andExpect(jsonPath("$.status").value("CALLED"));

        MvcResult examResult = mockMvc.perform(post("/api/doctor/appointments/{appointmentId}/exam-orders", appointmentId)
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "itemName": "胸部CT"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andReturn();
        long examOrderId = readLong(examResult, "id");

        mockMvc.perform(post("/api/patient/exams/{examOrderId}/finish", examOrderId)
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINISHED"));

        MvcResult returnApply = mockMvc.perform(post("/api/patient/return-requests")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "examOrderId": %d,
                                  "doctorId": 1
                                }
                                """.formatted(examOrderId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        long returnRequestId = readLong(returnApply, "id");

        mockMvc.perform(get("/api/doctor/return-requests/pending")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem((int) returnRequestId)));

        mockMvc.perform(post("/api/doctor/return-requests/{requestId}/approve", returnRequestId)
                        .header("Authorization", "Bearer " + doctorToken)
                        .param("visitDate", visitDate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/doctor/queue")
                        .header("Authorization", "Bearer " + doctorToken)
                        .param("visitDate", visitDate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.waiting.length()").value(1))
                .andExpect(jsonPath("$.waiting[0].type").value("RETURN"))
                .andExpect(jsonPath("$.waiting[0].status").value("WAITING"));
    }

    private long readLong(MvcResult result, String field) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get(field).asLong();
    }

    private String loginToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s",
                                  "password": "%s"
                                }
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("token").asText();
    }
}
