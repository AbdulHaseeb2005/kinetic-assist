package com.kineticassist.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kineticassist.backend.entity.*;
import com.kineticassist.backend.enums.*;
import com.kineticassist.backend.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class KineticAssistApiTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired UserRepository userRepository;
    @Autowired VehicleRepository vehicleRepository;
    @Autowired ServiceCategoryRepository categoryRepository;
    @Autowired ProviderServiceRepository providerServiceRepository;
    @Autowired ServiceRequestRepository requestRepository;
    @Autowired PaymentRepository paymentRepository;

    private final String password = "TestPass123!";

    // ------------------------------------------------------------------
    // auth
    // ------------------------------------------------------------------

    @Test
    void registerLoginAndRoleProtection() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "New Customer",
                                "email", "new.customer@test.com",
                                "phone", "+92 300 1112223",
                                "password", password))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "New Customer",
                                "email", "new.customer@test.com",
                                "phone", "+92 300 1112223",
                                "password", password))))
                .andExpect(status().isConflict());

        String customerToken = login("/api/auth/login", "new.customer@test.com", password);

        mockMvc.perform(get("/api/auth/me").header("Authorization", bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("new.customer@test.com"));

        // Customers cannot reach provider or admin endpoints
        mockMvc.perform(get("/api/provider/dashboard").header("Authorization", bearer(customerToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/dashboard").header("Authorization", bearer(customerToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "new.customer@test.com", "password", "wrong-password"))))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------
    // full customer -> provider workflow + earnings rules
    // ------------------------------------------------------------------

    @Test
    void fullRequestWorkflowWithPaymentAndReview() throws Exception {
        TestData data = createBaseData(true);

        String customerToken = login("/api/auth/login", data.customer.getEmail(), password);
        String providerToken = login("/api/auth/provider/login", data.provider.getEmail(), password);

        // customer creates a request
        MvcResult created = mockMvc.perform(post("/api/customer/requests")
                        .header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "vehicleId", data.vehicle.getId(),
                                "serviceCategoryId", data.category.getId(),
                                "problemType", "ENGINE_PROBLEM",
                                "paymentMethod", "CASH",
                                "description", "Engine will not start after a short drive.",
                                "landmark", "Near F-10 Markaz",
                                "address", "F-10 Markaz, Islamabad",
                                "latitude", 33.6938,
                                "longitude", 73.0651))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.statusHistory[0].status").value("PENDING"))
                .andReturn();

        long requestId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // provider sees it and accepts it
        mockMvc.perform(get("/api/provider/requests/available").header("Authorization", bearer(providerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(requestId));

        mockMvc.perform(post("/api/provider/requests/" + requestId + "/accept")
                        .header("Authorization", bearer(providerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.provider.id").value(data.provider.getId()));

        // invalid jump: ACCEPTED -> ARRIVED must be rejected
        mockMvc.perform(put("/api/provider/requests/" + requestId + "/status")
                        .header("Authorization", bearer(providerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "ARRIVED"))))
                .andExpect(status().isConflict());

        transition(providerToken, requestId, "ON_THE_WAY");
        transition(providerToken, requestId, "ARRIVED");
        transition(providerToken, requestId, "COMPLETED");

        // payment exists but is PENDING
        mockMvc.perform(get("/api/customer/requests/" + requestId).header("Authorization", bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.payment.status").value("PENDING"))
                .andExpect(jsonPath("$.payment.method").value("CASH"));

        // earnings ignore pending payments
        mockMvc.perform(get("/api/provider/earnings").header("Authorization", bearer(providerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEarned").value(0))
                .andExpect(jsonPath("$.pendingPayments[0].amount").value(1500.00));

        // provider confirms cash -> earnings include it
        mockMvc.perform(post("/api/provider/requests/" + requestId + "/payment/confirm")
                        .header("Authorization", bearer(providerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        mockMvc.perform(get("/api/provider/earnings").header("Authorization", bearer(providerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEarned").value(1500.00))
                .andExpect(jsonPath("$.paidPayments[0].status").value("PAID"));

        // customer reviews once; duplicate review rejected
        mockMvc.perform(post("/api/customer/requests/" + requestId + "/review")
                        .header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("rating", 5, "comment", "Great service", "tags", "Quick Response"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(5));

        mockMvc.perform(post("/api/customer/requests/" + requestId + "/review")
                        .header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("rating", 4))))
                .andExpect(status().isConflict());
    }

    // ------------------------------------------------------------------
    // two providers cannot accept the same request
    // ------------------------------------------------------------------

    @Test
    void secondProviderCannotAcceptSameRequest() throws Exception {
        TestData data = createBaseData(true);
        User secondProvider = createProvider("second.provider@test.com");

        String customerToken = login("/api/auth/login", data.customer.getEmail(), password);
        String firstToken = login("/api/auth/provider/login", data.provider.getEmail(), password);
        String secondToken = login("/api/auth/provider/login", secondProvider.getEmail(), password);

        long requestId = createPendingRequest(customerToken, data);

        mockMvc.perform(post("/api/provider/requests/" + requestId + "/accept")
                        .header("Authorization", bearer(firstToken)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/provider/requests/" + requestId + "/accept")
                        .header("Authorization", bearer(secondToken)))
                .andExpect(status().isConflict());
    }

    // ------------------------------------------------------------------
    // provider_service matching: provider only sees offered categories
    // ------------------------------------------------------------------

    @Test
    void availableRequestsAreFilteredByOfferedServices() throws Exception {
        TestData data = createBaseData(false);
        ServiceCategory towing = categoryRepository.save(new ServiceCategory(
                "Towing", "Towing service", new BigDecimal("2500.00"), 25, "towing"));

        User towingProvider = createProvider("towing.provider@test.com");
        providerServiceRepository.save(new ProviderService(towingProvider, towing));

        String customerToken = login("/api/auth/login", data.customer.getEmail(), password);
        String providerToken = login("/api/auth/provider/login", towingProvider.getEmail(), password);

        // pending request in a category the provider does not offer
        long requestId = createPendingRequest(customerToken, data);

        mockMvc.perform(get("/api/provider/requests/available").header("Authorization", bearer(providerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(post("/api/provider/requests/" + requestId + "/accept")
                        .header("Authorization", bearer(providerToken)))
                .andExpect(status().isForbidden());

        // admin assignment also rejects a provider without the category
        User admin = createAdmin("admin.test@test.com");
        String adminToken = login("/api/auth/admin/login", admin.getEmail(), password);
        mockMvc.perform(post("/api/admin/requests/" + requestId + "/assign")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("providerId", towingProvider.getId()))))
                .andExpect(status().isConflict());
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private void transition(String token, long requestId, String status) throws Exception {
        mockMvc.perform(put("/api/provider/requests/" + requestId + "/status")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", status))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(status));
    }

    private long createPendingRequest(String customerToken, TestData data) throws Exception {
        MvcResult created = mockMvc.perform(post("/api/customer/requests")
                        .header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "vehicleId", data.vehicle.getId(),
                                "serviceCategoryId", data.category.getId(),
                                "problemType", "BATTERY_DEAD",
                                "paymentMethod", "ONLINE_DEMO",
                                "description", "Battery is dead, need a jump start.",
                                "address", "G-11 Signal, Islamabad",
                                "latitude", 33.6844,
                                "longitude", 73.0479))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
    }

    private TestData createBaseData(boolean linkOfferedService) {
        User customer = createCustomer("customer.test@test.com");
        User provider = createProvider("provider.test@test.com");
        ServiceCategory category = categoryRepository.save(new ServiceCategory(
                "Mechanic", "Mechanic assistance", new BigDecimal("1500.00"), 15, "mechanic"));
        if (linkOfferedService) {
            providerServiceRepository.save(new ProviderService(provider, category));
        }
        Vehicle vehicle = vehicleRepository.save(new Vehicle(
                customer, "Toyota", "Corolla", 2022, "TST-1234", "White", true));
        return new TestData(customer, provider, category, vehicle);
    }

    private User createCustomer(String email) {
        return userRepository.save(new User("Test Customer", email, "+92 300 1234567",
                passwordEncoder.encode(password), Role.CUSTOMER));
    }

    private User createProvider(String email) {
        return userRepository.save(new User("Test Provider", email, "+92 321 7654321",
                passwordEncoder.encode(password), Role.PROVIDER));
    }

    private User createAdmin(String email) {
        return userRepository.save(new User("Test Admin", email, "+92 300 0000000",
                passwordEncoder.encode(password), Role.ADMIN));
    }

    private String login(String path, String email, String rawPassword) throws Exception {
        MvcResult result = mockMvc.perform(post(path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", rawPassword))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private record TestData(User customer, User provider, ServiceCategory category, Vehicle vehicle) {
    }
}
