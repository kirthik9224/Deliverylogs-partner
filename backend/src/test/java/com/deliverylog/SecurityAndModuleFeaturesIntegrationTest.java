package com.deliverylog;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.repository.DeliveryPartnerRepository;
import com.deliverylog.security.AuthRateLimitFilter;
import com.deliverylog.service.WalletService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndModuleFeaturesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WalletService walletService;

    @Autowired
    private DeliveryPartnerRepository partnerRepository;

    @Autowired
    private AuthRateLimitFilter authRateLimitFilter;

    @AfterEach
    void cleanupRateLimiter() {
        authRateLimitFilter.resetBuckets();
    }

    private JsonNode register(String email, String phone) throws Exception {
        String body = """
                {
                  "fullName": "Security QA",
                  "email": "%s",
                  "mobileNumber": "%s",
                  "password": "Password@123",
                  "vehicleType": "Motorcycle",
                  "vehicleNumber": "KA-01-SEC-1001",
                  "city": "Bengaluru",
                  "deliveryZone": "HSR"
                }
                """.formatted(email, phone);
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    private String loginAs(String identifier, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + identifier + "\",\"password\":\"" + password + "\",\"rememberMe\":false}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test
    void adminRbacEnforcedAndSupportTicketLifecycleWorks() throws Exception {
        JsonNode partner = register("rbac.partner@deliverylog.demo", "9711111111");
        String partnerAuth = "Bearer " + partner.get("accessToken").asText();

        mockMvc.perform(get("/api/admin/complaints").header("Authorization", partnerAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/partners").header("Authorization", partnerAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/support/tickets").header("Authorization", partnerAuth))
                .andExpect(status().isForbidden());

        MvcResult createdTicket = mockMvc.perform(post("/api/support/tickets")
                        .header("Authorization", partnerAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"Payments\",\"subject\":\"Payout inquiry\",\"description\":\"Checking payout batch\",\"priority\":\"HIGH\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long ticketId = objectMapper.readTree(createdTicket.getResponse().getContentAsString()).get("id").asLong();

        String adminAuth = "Bearer " + loginAs("admin@deliverylog.demo", "Admin@123");
        mockMvc.perform(get("/api/admin/partners").header("Authorization", adminAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));

        mockMvc.perform(patch("/api/admin/support/tickets/" + ticketId)
                        .header("Authorization", adminAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\",\"resolutionNotes\":\"Settled in batch PAY-2026-W48\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolutionNotes").value("Settled in batch PAY-2026-W48"));
    }

    @Test
    void concurrentWalletWithdrawalsCannotOverdrawBalance() throws Exception {
        JsonNode partnerNode = register("wallet.lock@deliverylog.demo", "9722222222");
        String auth = "Bearer " + partnerNode.get("accessToken").asText();
        long partnerId = partnerNode.get("user").get("partnerId").asLong();

        DeliveryPartner partner = partnerRepository.findById(partnerId).orElseThrow();
        walletService.creditOrderEarning(partner, null, new BigDecimal("100.00"), "Seed balance");

        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            tasks.add(() -> mockMvc.perform(post("/api/wallet/withdraw")
                            .header("Authorization", auth)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\":75.00,\"destination\":\"UPI •••• 9900\"}"))
                    .andReturn()
                    .getResponse()
                    .getStatus());
        }
        List<Future<Integer>> futures = pool.invokeAll(tasks);
        pool.shutdown();

        long okCount = 0;
        for (Future<Integer> f : futures) {
            if (f.get() == 200) okCount++;
        }
        assertEquals(1L, okCount, "Exactly one ₹75 withdrawal should succeed from a ₹100 balance");

        mockMvc.perform(get("/api/wallet").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableBalance").value(25.00));
    }

    @Test
    void authHardeningPasswordStrengthRevocationResetAndRateLimit() throws Exception {
        // Weak password must be rejected
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Weak Pass\",\"email\":\"weak@deliverylog.demo\",\"mobileNumber\":\"9733333333\",\"password\":\"weak12\",\"vehicleType\":\"Scooter\",\"vehicleNumber\":\"KA-01-WK-1\"}"))
                .andExpect(status().isBadRequest());

        JsonNode user = register("auth.hard@deliverylog.demo", "9744444444");
        long userId = user.get("user").get("userId").asLong();
        String refreshToken = user.get("refreshToken").asText();

        // Logout revokes refresh token
        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isUnauthorized());

        // Admin issues reset token -> user resets password -> old password fails -> new works -> token single-use
        String adminAuth = "Bearer " + loginAs("admin@deliverylog.demo", "Admin@123");
        MvcResult resetIssue = mockMvc.perform(post("/api/admin/users/" + userId + "/reset-token")
                        .header("Authorization", adminAuth))
                .andExpect(status().isOk())
                .andReturn();
        String resetToken = objectMapper.readTree(resetIssue.getResponse().getContentAsString())
                .get("resetToken").asText();

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + resetToken + "\",\"newPassword\":\"NewStrong@99\"}"))
                .andExpect(status().isOk());

        // Token cannot be reused
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + resetToken + "\",\"newPassword\":\"Another@99\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"auth.hard@deliverylog.demo\",\"password\":\"Password@123\"}"))
                .andExpect(status().isUnauthorized());

        loginAs("auth.hard@deliverylog.demo", "NewStrong@99");

        // Rate limit filter burst check (threshold 2)
        AuthRateLimitFilter strictLimiter = new AuthRateLimitFilter(2);
        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/auth/login");
            req.setRemoteAddr("10.20.30.40");
            MockHttpServletResponse res = new MockHttpServletResponse();
            strictLimiter.doFilter(req, res, new MockFilterChain());
            assertEquals(200, res.getStatus());
        }
        MockHttpServletRequest blockedReq = new MockHttpServletRequest("POST", "/api/auth/login");
        blockedReq.setRemoteAddr("10.20.30.40");
        MockHttpServletResponse blockedRes = new MockHttpServletResponse();
        strictLimiter.doFilter(blockedReq, blockedRes, new MockFilterChain());
        assertEquals(429, blockedRes.getStatus());
    }

    @Test
    void searchCsvExportShiftConflictCancelSecurityHeadersAndOpenApi() throws Exception {
        String demoAuth = "Bearer " + loginAs("arjun.sharma@deliverylog.demo", "Demo@123");

        // Dashboard includes performance metrics + correlation/security headers
        mockMvc.perform(get("/api/dashboard/summary").header("Authorization", demoAuth))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(jsonPath("$.performance.completionRatePct").isNumber())
                .andExpect(jsonPath("$.performance.onTimeRatePct").isNumber());

        // History search + CSV export
        mockMvc.perform(get("/api/orders/history?q=ZMT").header("Authorization", demoAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))));

        MvcResult csvRes = mockMvc.perform(get("/api/earnings/export?range=ALL").header("Authorization", demoAuth))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn();
        assertTrue(csvRes.getResponse().getContentAsString().startsWith("EarnedAt,OrderCode,Platform"));

        // Shift scheduling overlap & cancellation
        LocalDateTime s1Start = LocalDateTime.now().plusDays(2).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime s1End = s1Start.plusHours(4);
        String s1Body = """
                {"shiftTitle":"Future Morning Slot","scheduledStart":"%s","scheduledEnd":"%s"}
                """.formatted(s1Start, s1End);
        MvcResult s1 = mockMvc.perform(post("/api/shifts/schedule")
                        .header("Authorization", demoAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(s1Body))
                .andExpect(status().isCreated())
                .andReturn();
        long shiftId = objectMapper.readTree(s1.getResponse().getContentAsString()).get("id").asLong();

        // Overlapping shift must be rejected with 409 Conflict
        String overlapBody = """
                {"shiftTitle":"Overlapping Slot","scheduledStart":"%s","scheduledEnd":"%s"}
                """.formatted(s1Start.plusHours(1), s1End.plusHours(1));
        mockMvc.perform(post("/api/shifts/schedule")
                        .header("Authorization", demoAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overlapBody))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/shifts/" + shiftId + "/cancel").header("Authorization", demoAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // OpenAPI JSON reachable
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").isNotEmpty());
    }
}
