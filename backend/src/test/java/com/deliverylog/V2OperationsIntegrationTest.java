package com.deliverylog;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.Order;
import com.deliverylog.entity.Shift;
import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.entity.enums.ShiftStatus;
import com.deliverylog.repository.DeliveryPartnerRepository;
import com.deliverylog.repository.OrderRepository;
import com.deliverylog.repository.ShiftRepository;
import com.deliverylog.service.OperationsSchedulerService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
class V2OperationsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private DeliveryPartnerRepository partnerRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private ShiftRepository shiftRepository;
    @Autowired private OperationsSchedulerService schedulerService;

    private JsonNode loginAs(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + email + "\",\"password\":\"" + password + "\",\"rememberMe\":false}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    private JsonNode registerPartner(String email, String mobile) throws Exception {
        String payload = """
                {
                  "fullName": "V2 Test Partner",
                  "email": "%s",
                  "mobileNumber": "%s",
                  "password": "V2User@123",
                  "vehicleType": "Motorcycle",
                  "vehicleNumber": "KA01V2%s",
                  "city": "Bengaluru",
                  "deliveryZone": "Indiranagar"
                }
                """.formatted(email, mobile, mobile.substring(mobile.length() - 4));
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    @Test
    void adminOverviewDispatchSuspendAuditAndShiftRoster() throws Exception {
        JsonNode partnerAuth = registerPartner("v2.dispatch@deliverylog.demo", "9711112233");
        String partnerToken = "Bearer " + partnerAuth.get("accessToken").asText();
        String partnerRefresh = partnerAuth.get("refreshToken").asText();
        long partnerId = partnerAuth.get("user").get("partnerId").asLong();

        // Partners must be denied V2 admin operations endpoints
        mockMvc.perform(get("/api/admin/overview").header("Authorization", partnerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/orders").header("Authorization", partnerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/audit-logs").header("Authorization", partnerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/analytics").header("Authorization", partnerToken))
                .andExpect(status().isForbidden());

        JsonNode adminAuth = loginAs("admin@deliverylog.demo", "Admin@123");
        String adminToken = "Bearer " + adminAuth.get("accessToken").asText();

        // Admin fleet overview
        mockMvc.perform(get("/api/admin/overview").header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPartners").value(greaterThanOrEqualTo(2)));

        // Admin creates and dispatches an order to the synthetic partner
        String createOrderPayload = """
                {
                  "platform": "SWIGGY",
                  "pickupName": "Truffles Indiranagar",
                  "pickupAddress": "100 Feet Rd, Indiranagar",
                  "dropoffAddress": "HAL 2nd Stage, Bengaluru",
                  "customerName": "Kiran Rao",
                  "customerPhone": "9876509988",
                  "orderItemsSummary": "2x Peri Peri Burger",
                  "itemCount": 2,
                  "orderValue": 480.00,
                  "estimatedDistanceKm": 3.20,
                  "estimatedDurationMin": 25,
                  "estimatedEarnings": 75.00,
                  "assignPartnerId": %d
                }
                """.formatted(partnerId);

        mockMvc.perform(post("/api/admin/orders")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createOrderPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assignedPartnerId").value(partnerId))
                .andExpect(jsonPath("$.status").value("ASSIGNED"));

        mockMvc.perform(get("/api/orders/assignments").header("Authorization", partnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].pickupName").value("Truffles Indiranagar"));

        // Admin schedules then cancels a partner shift
        LocalDateTime sStart = LocalDateTime.now().plusDays(4).withHour(10).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime sEnd = sStart.plusHours(4);
        String adminShiftBody = """
                {
                  "partnerId": %d,
                  "shiftTitle": "Admin Assigned Shift",
                  "scheduledStart": "%s",
                  "scheduledEnd": "%s",
                  "notes": "Peak coverage"
                }
                """.formatted(partnerId, sStart.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME), sEnd.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        MvcResult shiftRes = mockMvc.perform(post("/api/admin/shifts")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminShiftBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andReturn();
        long shiftId = objectMapper.readTree(shiftRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/admin/shifts/" + shiftId + "/cancel").header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Admin analytics, CSV & immutable audit logs
        mockMvc.perform(get("/api/admin/analytics?period=MONTHLY").header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scope").value("FLEET"));

        mockMvc.perform(get("/api/admin/reports/operations.csv?period=WEEKLY").header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(containsString("DateLabel,DeliveredCount")));

        mockMvc.perform(get("/api/admin/audit-logs").header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].actionType", hasItems("CREATE_ORDER", "ASSIGN_ORDER", "CREATE_SHIFT", "CANCEL_SHIFT")));

        // Admin suspends partner -> existing access token & refresh token must be blocked immediately
        mockMvc.perform(patch("/api/admin/partners/" + partnerId + "/status")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false,\"reason\":\"Compliance review\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get("/api/orders/assignments").header("Authorization", partnerToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + partnerRefresh + "\"}"))
                .andExpect(status().isUnauthorized());

        // Reactivating restores access
        mockMvc.perform(patch("/api/admin/partners/" + partnerId + "/status")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":true,\"reason\":\"Cleared\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
        loginAs("v2.dispatch@deliverylog.demo", "V2User@123");
    }

    @Test
    void attendanceCheckInOutActivityAnalyticsAndCsvExports() throws Exception {
        JsonNode partnerAuth = loginAs("arjun.sharma@deliverylog.demo", "Demo@123");
        String token = "Bearer " + partnerAuth.get("accessToken").asText();

        // Check in, block duplicate active check-in with 409, then check out
        mockMvc.perform(post("/api/attendance/check-in")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"Morning start\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adherenceStatus").isNotEmpty());

        mockMvc.perform(post("/api/attendance/check-in")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/attendance/check-out")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"Shift wrapped\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workedMinutes").value(greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/attendance").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.totalRecords").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.summary.currentlyCheckedIn").value(false));

        // Activity log + Multi-period Analytics + CSV Exports + Notification Filters
        mockMvc.perform(get("/api/activity").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].activityType", hasItems("ATTENDANCE_CHECK_IN", "ATTENDANCE_CHECK_OUT")));

        mockMvc.perform(get("/api/analytics/performance?period=MONTHLY").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("MONTHLY"))
                .andExpect(jsonPath("$.series").isArray())
                .andExpect(jsonPath("$.platformBreakdown", hasSize(3)));

        mockMvc.perform(get("/api/orders/history/export?status=ALL").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(containsString("OrderCode,Platform")));

        mockMvc.perform(get("/api/wallet/transactions/export").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(containsString("TxReference,Type")));

        mockMvc.perform(get("/api/notifications?category=SHIFT&unreadOnly=false").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void deliveryProofValidationSseTicketAndSchedulerIdempotency() throws Exception {
        JsonNode partnerAuth = loginAs("arjun.sharma@deliverylog.demo", "Demo@123");
        String token = "Bearer " + partnerAuth.get("accessToken").asText();
        long partnerId = partnerAuth.get("user").get("partnerId").asLong();

        // Advance one assigned order to ARRIVED_AT_DROPOFF and ensure spoofed proof DataURL fails with 400
        MvcResult assignRes = mockMvc.perform(get("/api/orders/assignments").header("Authorization", token))
                .andExpect(status().isOk())
                .andReturn();
        long orderId = objectMapper.readTree(assignRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        Order order = orderRepository.findById(orderId).orElseThrow();
        order.setStatus(OrderStatus.ARRIVED_AT_DROPOFF);
        order.setAssignedPartner(partnerRepository.findById(partnerId).orElseThrow());
        orderRepository.save(order);

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetStatus\":\"DELIVERED\",\"imageDataUrl\":\"data:image/png;base64,bm90LWFuLWltYWdl\",\"recipientName\":\"Tester\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("JPG, JPEG, and PNG")));

        // SSE single-use ticket exchange
        MvcResult ticketRes = mockMvc.perform(post("/api/events/ticket").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticket").isNotEmpty())
                .andReturn();
        String ticket = objectMapper.readTree(ticketRes.getResponse().getContentAsString()).get("ticket").asText();

        mockMvc.perform(get("/api/events/stream?ticket=" + ticket))
                .andExpect(status().isOk());

        // Single-use ticket cannot be replayed
        mockMvc.perform(get("/api/events/stream?ticket=" + ticket))
                .andExpect(status().isUnauthorized());

        // Shift reminder scheduler is idempotent
        DeliveryPartner partner = partnerRepository.findById(partnerId).orElseThrow();
        Shift dueShift = new Shift();
        dueShift.setPartner(partner);
        dueShift.setShiftTitle("Imminent Reminder Shift");
        dueShift.setScheduledStart(LocalDateTime.now().plusMinutes(10));
        dueShift.setScheduledEnd(LocalDateTime.now().plusHours(2));
        dueShift.setStatus(ShiftStatus.SCHEDULED);
        dueShift.setReminderSent(false);
        shiftRepository.save(dueShift);

        int firstPass = schedulerService.sendUpcomingShiftReminders();
        int secondPass = schedulerService.sendUpcomingShiftReminders();
        assertTrue(firstPass >= 1);
        assertEquals(0, secondPass);
    }
}
