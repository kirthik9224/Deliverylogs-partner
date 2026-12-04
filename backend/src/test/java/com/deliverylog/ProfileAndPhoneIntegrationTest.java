package com.deliverylog;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileAndPhoneIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private byte[] createRealImageBytes(String format) throws Exception {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(69, 116, 155));
        g.fillRect(0, 0, 32, 32);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, format, out);
        return out.toByteArray();
    }

    private JsonNode registerPartner(String email, String phone) throws Exception {
        String payload = """
                {
                  "fullName": "Test Partner",
                  "email": "%s",
                  "mobileNumber": "%s",
                  "password": "Password@123",
                  "vehicleType": "Motorcycle",
                  "vehicleNumber": "KA-01-XY-9999",
                  "licenseNumber": "KA01-2026-0011",
                  "city": "Bengaluru",
                  "deliveryZone": "Koramangala"
                }
                """.formatted(email, phone);
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    @Test
    void photoEndpointsRequireAuthenticationAndEnforcePartnerOwnership() throws Exception {
        mockMvc.perform(get("/api/profile/photo")).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/profile/photo")).andExpect(status().isUnauthorized());

        JsonNode partnerA = registerPartner("owner.a@deliverylog.demo", "9111111111");
        JsonNode partnerB = registerPartner("owner.b@deliverylog.demo", "9222222222");
        String tokenA = "Bearer " + partnerA.get("accessToken").asText();
        String tokenB = "Bearer " + partnerB.get("accessToken").asText();
        long partnerAId = partnerA.get("user").get("partnerId").asLong();

        byte[] pngBytes = createRealImageBytes("png");
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", pngBytes);

        mockMvc.perform(multipart("/api/profile/photo").file(file).header("Authorization", tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profilePhotoUrl", startsWith("/api/profile/photo")));

        // Partner A can retrieve their own photo
        mockMvc.perform(get("/api/profile/photo/" + partnerAId).header("Authorization", tokenA))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));

        // Partner B is denied access to Partner A's photo
        mockMvc.perform(get("/api/profile/photo/" + partnerAId).header("Authorization", tokenB))
                .andExpect(status().isForbidden());

        // Operations Admin can inspect Partner A's photo (SEC-02)
        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"admin@deliverylog.demo\",\"password\":\"Admin@123\",\"rememberMe\":false}"))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = "Bearer " + objectMapper.readTree(adminLogin.getResponse().getContentAsString())
                .get("accessToken").asText();
        mockMvc.perform(get("/api/profile/photo/" + partnerAId).header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));
    }

    @Test
    void photoUploadValidatesMagicBytesSizePersistsAndSupportsReplaceAndDelete() throws Exception {
        JsonNode partner = registerPartner("photo.partner@deliverylog.demo", "9333333333");
        String token = "Bearer " + partner.get("accessToken").asText();

        // Spoofed extension (.png with text bytes) must fail
        MockMultipartFile spoofed = new MockMultipartFile(
                "file", "fake.png", "image/png", "not-actually-an-image".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/profile/photo").file(spoofed).header("Authorization", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("JPG, JPEG, and PNG")));

        // Oversized (> 2 MB) file must fail cleanly
        byte[] oversized = new byte[2 * 1024 * 1024 + 512];
        oversized[0] = (byte) 0xFF;
        oversized[1] = (byte) 0xD8;
        oversized[2] = (byte) 0xFF;
        MockMultipartFile tooBig = new MockMultipartFile("file", "huge.jpg", "image/jpeg", oversized);
        mockMvc.perform(multipart("/api/profile/photo").file(tooBig).header("Authorization", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("2 MB")));

        // Upload real PNG
        byte[] pngBytes = createRealImageBytes("png");
        MockMultipartFile pngFile = new MockMultipartFile("file", "avatar.png", "image/png", pngBytes);
        mockMvc.perform(multipart("/api/profile/photo").file(pngFile).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profilePhotoUrl", startsWith("/api/profile/photo")));

        // Retrieve after fresh login
        MvcResult relogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"photo.partner@deliverylog.demo\",\"password\":\"Password@123\",\"rememberMe\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.profilePhotoUrl", startsWith("/api/profile/photo")))
                .andReturn();
        String freshToken = "Bearer " + objectMapper.readTree(relogin.getResponse().getContentAsString()).get("accessToken").asText();

        MvcResult fetchedPng = mockMvc.perform(get("/api/profile/photo").header("Authorization", freshToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andReturn();
        assertArrayEquals(pngBytes, fetchedPng.getResponse().getContentAsByteArray());

        // Replace with real JPEG
        byte[] jpgBytes = createRealImageBytes("jpg");
        MockMultipartFile jpgFile = new MockMultipartFile("file", "photo.jpeg", "image/jpeg", jpgBytes);
        mockMvc.perform(multipart("/api/profile/photo").file(jpgFile).header("Authorization", freshToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profilePhotoUrl", startsWith("/api/profile/photo")));

        MvcResult fetchedJpg = mockMvc.perform(get("/api/profile/photo").header("Authorization", freshToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andReturn();
        assertArrayEquals(jpgBytes, fetchedJpg.getResponse().getContentAsByteArray());

        // Remove photo
        mockMvc.perform(delete("/api/profile/photo").header("Authorization", freshToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profilePhotoUrl").value(nullValue()));

        mockMvc.perform(get("/api/profile/photo").header("Authorization", freshToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void phoneValidationUpdateAndReloginPersistenceWorkEndToEnd() throws Exception {
        JsonNode partner = registerPartner("phone.partner@deliverylog.demo", "9444444444");
        registerPartner("other.partner@deliverylog.demo", "9555555555");
        String token = "Bearer " + partner.get("accessToken").asText();

        String[] invalidPhones = {"987654321", "98765432101", "98765abc10", "98765@3210", "98765 3210", ""};
        for (String badPhone : invalidPhones) {
            String body = """
                    {"fullName":"Test Partner","mobileNumber":"%s","vehicleType":"Motorcycle","vehicleNumber":"KA-01-XY-9999"}
                    """.formatted(badPhone);
            mockMvc.perform(put("/api/profile")
                            .header("Authorization", token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }

        // Duplicate phone number owned by another partner must return 409 Conflict
        mockMvc.perform(put("/api/profile")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Test Partner\",\"mobileNumber\":\"9555555555\",\"vehicleType\":\"Motorcycle\",\"vehicleNumber\":\"KA-01-XY-9999\"}"))
                .andExpect(status().isConflict());

        // Valid 10-digit update (even with outer spaces) succeeds and normalizes
        mockMvc.perform(put("/api/profile")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Updated Partner\",\"mobileNumber\":\" 9666666666 \",\"vehicleType\":\"Electric Scooter\",\"vehicleNumber\":\"KA-05-NN-7777\",\"city\":\"Mysuru\",\"deliveryZone\":\"Central\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mobileNumber").value("9666666666"))
                .andExpect(jsonPath("$.city").value("Mysuru"))
                .andExpect(jsonPath("$.partnerCode").value(partner.get("user").get("partnerCode").asText()));

        // Re-login using the NEW phone number succeeds and returns persisted phone number
        MvcResult loginByNewPhone = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"9666666666\",\"password\":\"Password@123\",\"rememberMe\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.mobileNumber").value("9666666666"))
                .andExpect(jsonPath("$.user.city").value("Mysuru"))
                .andReturn();

        String newToken = "Bearer " + objectMapper.readTree(loginByNewPhone.getResponse().getContentAsString()).get("accessToken").asText();
        mockMvc.perform(get("/api/profile").header("Authorization", newToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mobileNumber").value("9666666666"));
    }
}
