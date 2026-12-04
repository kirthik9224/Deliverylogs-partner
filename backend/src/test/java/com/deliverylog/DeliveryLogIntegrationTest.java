package com.deliverylog;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DeliveryLogIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void protectedEndpointRejectsUnauthenticatedRequests() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void fullPartnerWorkflowEndToEndAgainstDatabase() throws Exception {
        // 1. Login with seeded demo account
        String loginJson = """
                {"identifier":"arjun.sharma@deliverylog.demo","password":"Demo@123","rememberMe":true}
                """;
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.fullName").value("Arjun Sharma"))
                .andReturn();

        JsonNode loginNode = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginNode.get("accessToken").asText();
        String authHeader = "Bearer " + token;

        // 2. Dashboard summary
        mockMvc.perform(get("/api/dashboard/summary").header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newAssignmentsCount").value(greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.completedDeliveriesCount").value(greaterThanOrEqualTo(3)));

        // 3. Get pending assignments
        MvcResult assignResult = mockMvc.perform(get("/api/orders/assignments").header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))))
                .andReturn();

        JsonNode assignments = objectMapper.readTree(assignResult.getResponse().getContentAsString());
        long acceptOrderId = assignments.get(0).get("id").asLong();
        long rejectOrderId = assignments.get(1).get("id").asLong();

        // 4. Reject one assignment with reason
        MvcResult reasonsRes = mockMvc.perform(get("/api/orders/rejection-reasons").header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andReturn();
        long reasonId = objectMapper.readTree(reasonsRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        mockMvc.perform(post("/api/orders/" + rejectOrderId + "/reject")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rejectionReasonId\":" + reasonId + ",\"notes\":\"Too far from current zone\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        // 5. Invalid direct jump from ASSIGNED -> DELIVERED must fail
        mockMvc.perform(patch("/api/orders/" + acceptOrderId + "/status")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetStatus\":\"DELIVERED\"}"))
                .andExpect(status().isBadRequest());

        // 6. Accept assignment and step through full lifecycle
        mockMvc.perform(post("/api/orders/" + acceptOrderId + "/accept")
                        .header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        // Tracking check + update demo location
        mockMvc.perform(get("/api/tracking/" + acceptOrderId).header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingMode").value("DEMO"));

        mockMvc.perform(post("/api/tracking/" + acceptOrderId + "/location")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"latitude\":12.9710,\"longitude\":77.6400,\"sourceMode\":\"DEMO\",\"speedKmh\":26.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.routeHistory", hasSize(greaterThanOrEqualTo(2))));

        String[] steps = {
                "NAVIGATING_TO_PICKUP",
                "ARRIVED_AT_PICKUP",
                "PICKUP_CONFIRMED",
                "IN_TRANSIT",
                "ARRIVED_AT_DROPOFF"
        };
        for (String step : steps) {
            mockMvc.perform(patch("/api/orders/" + acceptOrderId + "/status")
                            .header("Authorization", authHeader)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"targetStatus\":\"" + step + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.order.status").value(step));
        }

        // Complete delivery with customer confirmation
        mockMvc.perform(patch("/api/orders/" + acceptOrderId + "/status")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetStatus\":\"DELIVERED\",\"customerConfirmationCode\":\"4829\",\"recipientName\":\"Customer Verified\",\"proofNotes\":\"Handed over cleanly\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.order.status").value("DELIVERED"))
                .andExpect(jsonPath("$.completion.totalEarned").value(greaterThan(0.0)));

        // 7. Shifts start and end
        mockMvc.perform(post("/api/shifts/start")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shiftTitle\":\"QA Test Shift\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(post("/api/shifts/end")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"Finished QA shift\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 8. Account linking connect & disconnect
        MvcResult connectRes = mockMvc.perform(post("/api/accounts/connect")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"platformName\":\"AMAZON\",\"displayHandle\":\"arjun.amz\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.connectionStatus").value("CONNECTED"))
                .andReturn();
        long amzId = objectMapper.readTree(connectRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/accounts/" + amzId).header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.connectionStatus").value("DISCONNECTED"));

        // 9. Support ticket + FAQs + Notifications + Earnings + Profile
        mockMvc.perform(post("/api/support/tickets")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"Orders\",\"subject\":\"Sample inquiry\",\"description\":\"Testing ticket creation\",\"priority\":\"MEDIUM\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketNumber").isNotEmpty());

        mockMvc.perform(get("/api/earnings/summary").header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyChart", hasSize(7)));

        mockMvc.perform(get("/api/notifications").header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThan(0))));

        mockMvc.perform(put("/api/profile")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Arjun Sharma\",\"mobileNumber\":\"9876543210\",\"vehicleType\":\"Electric Scooter\",\"vehicleNumber\":\"KA-01-EV-4829\",\"city\":\"Bengaluru\",\"deliveryZone\":\"Indiranagar\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryZone").value("Indiranagar"));

        // 10. Order History Timing Filters (BEFORE_TIME, ON_TIME, AFTER_TIME) & Reviews
        mockMvc.perform(get("/api/orders/history?timing=BEFORE_TIME").header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.content[0].timingStatus").value("BEFORE_TIME"));

        mockMvc.perform(get("/api/reviews").header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReviews").value(greaterThanOrEqualTo(3)));

        // 11. 53 Problem Catalog & Customer -> Company -> Authority -> Partner Chat/Call Escalation
        MvcResult problemsRes = mockMvc.perform(get("/api/complaints/problems").header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(53)))
                .andReturn();
        long problemId = objectMapper.readTree(problemsRes.getResponse().getContentAsString()).get(2).get("id").asLong();

        MvcResult raisedRes = mockMvc.perform(post("/api/complaints/customer-raise")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":" + acceptOrderId + ",\"problemId\":" + problemId + ",\"orderCondition\":\"DELIVERED\",\"description\":\"Wrong item packed\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.workflowStage").value("CUSTOMER_RAISED"))
                .andReturn();
        long complaintId = objectMapper.readTree(raisedRes.getResponse().getContentAsString()).get("id").asLong();

        // Partner cannot chat/call BEFORE company authorities escalate, and cannot invoke ADMIN-only stages
        mockMvc.perform(post("/api/complaints/" + complaintId + "/messages")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channelType\":\"CHAT\",\"messageText\":\"Trying before escalation\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/complaints/" + complaintId + "/analyze")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"analysisNotes\":\"Unauthorized partner analyze\"}"))
                .andExpect(status().isForbidden());

        MvcResult adminLoginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"admin@deliverylog.demo\",\"password\":\"Admin@123\",\"rememberMe\":false}"))
                .andExpect(status().isOk())
                .andReturn();
        String adminHeader = "Bearer " + objectMapper.readTree(adminLoginRes.getResponse().getContentAsString())
                .get("accessToken").asText();

        mockMvc.perform(post("/api/complaints/" + complaintId + "/analyze")
                        .header("Authorization", adminHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"analysisNotes\":\"Reviewed kitchen bill\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowStage").value("COMPANY_ANALYZING"));

        mockMvc.perform(post("/api/complaints/" + complaintId + "/escalate")
                        .header("Authorization", adminHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"authorityName\":\"Ops Lead\",\"authorityNotes\":\"Escalate to partner\",\"salaryImpactType\":\"PENALTY\",\"salaryImpactAmount\":25.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowStage").value("ESCALATED_TO_PARTNER"));

        mockMvc.perform(post("/api/complaints/" + complaintId + "/messages")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channelType\":\"CALL\",\"senderRole\":\"AUTHORITY\",\"messageText\":\"Called customer to apologize\",\"callDurationSec\":95}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowStage").value("PARTNER_IN_PROGRESS"))
                .andExpect(jsonPath("$.messages[-1].senderRole").value("PARTNER"));

        // Partner cannot self-waive penalty
        mockMvc.perform(post("/api/complaints/" + complaintId + "/resolve")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolutionNotes\":\"Self waive attempt\",\"waivePenalty\":true}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/complaints/" + complaintId + "/resolve")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolutionNotes\":\"Resolved with customer\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowStage").value("RESOLVED"));

        // 12. Partner Wallet, Withdraw, Transaction History & Issue-Aware Salary Calculator
        mockMvc.perform(get("/api/wallet").header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableBalance").value(greaterThan(0.0)))
                .andExpect(jsonPath("$.salaryBreakdown.netCalculatedSalary").value(greaterThan(0.0)));

        mockMvc.perform(post("/api/wallet/withdraw")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":100.00,\"destination\":\"UPI •••• 4821\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.txType").value("WITHDRAWAL"));

        mockMvc.perform(get("/api/wallet/transactions").header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThan(0))));

        mockMvc.perform(post("/api/wallet/calculate-salary")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"baseOrderEarnings\":500,\"beforeTimeCount\":2,\"onTimeCount\":1,\"afterTimeCount\":1,\"tipsAmount\":40,\"selectedProblemIds\":[" + problemId + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.netSalary").value(greaterThan(0.0)));
    }

    @Test
    void registerNewPartnerWorksAndPreventsDuplicateEmail() throws Exception {
        String registerPayload = """
                {
                  "fullName": "Priya Nair",
                  "email": "priya.nair@deliverylog.demo",
                  "mobileNumber": "9988776655",
                  "password": "Password@123",
                  "vehicleType": "Scooter",
                  "vehicleNumber": "KA-03-AB-1234",
                  "city": "Bengaluru",
                  "deliveryZone": "HSR Layout"
                }
                """;
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("priya.nair@deliverylog.demo"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isConflict());
    }
}
