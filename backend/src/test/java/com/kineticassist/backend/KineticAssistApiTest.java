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
    @Autowired ProviderProfileRepository providerProfileRepository;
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

        // unverified accounts cannot log in until the email link is opened
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "new.customer@test.com", "password", password))))
                .andExpect(status().isForbidden());

        User registered = userRepository.findByEmailIgnoreCase("new.customer@test.com").orElseThrow();
        assertThat(registered.isEmailVerified()).isFalse();
        assertThat(registered.getVerificationToken()).isNotBlank();

        mockMvc.perform(get("/api/auth/verify-email").param("token", registered.getVerificationToken()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());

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
    // forgot password -> email token -> reset works for customer and admin
    // ------------------------------------------------------------------

    @Test
    void forgotPasswordAndResetFlow() throws Exception {
        User customer = createCustomer("forgot.customer@test.com");
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", customer.getEmail()))))
                .andExpect(status().isOk());

        User resetUser = userRepository.findByEmailIgnoreCase(customer.getEmail()).orElseThrow();
        assertThat(resetUser.getPasswordResetToken()).isNotBlank();

        mockMvc.perform(get("/api/auth/reset-password").param("token", resetUser.getPasswordResetToken()))
                .andExpect(status().isOk());

        // mismatched passwords rejected
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("token", resetUser.getPasswordResetToken())
                        .param("newPassword", "NewPass123!")
                        .param("confirmPassword", "Different1!"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("token", resetUser.getPasswordResetToken())
                        .param("newPassword", "NewPass123!")
                        .param("confirmPassword", "NewPass123!"))
                .andExpect(status().isOk());

        login("/api/auth/login", customer.getEmail(), "NewPass123!");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", customer.getEmail(), "password", password))))
                .andExpect(status().isForbidden());

        // admin accounts use the same flow
        User admin = createAdmin("forgot.admin@test.com");
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", admin.getEmail()))))
                .andExpect(status().isOk());
        User resetAdmin = userRepository.findByEmailIgnoreCase(admin.getEmail()).orElseThrow();
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("token", resetAdmin.getPasswordResetToken())
                        .param("newPassword", "AdminPass123!")
                        .param("confirmPassword", "AdminPass123!"))
                .andExpect(status().isOk());
        login("/api/auth/admin/login", admin.getEmail(), "AdminPass123!");
    }

    // ------------------------------------------------------------------
    // provider self-registration -> admin verification -> email verification
    // ------------------------------------------------------------------

    @Test
    void providerRegistrationRequiresAdminAndEmailVerification() throws Exception {
        User admin = createAdmin("admin.provider.verify@test.com");
        String adminToken = login("/api/auth/admin/login", admin.getEmail(), password);

        mockMvc.perform(post("/api/auth/provider/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Self Registered Provider",
                                "email", "self.provider@test.com",
                                "phone", "+92 322 4445566",
                                "password", password,
                                "skills", "Mechanic",
                                "bio", "Self registered"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PROVIDER"))
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.emailVerified").value(false));

        User provider = userRepository.findByEmailIgnoreCase("self.provider@test.com").orElseThrow();
        assertThat(provider.getRole()).isEqualTo(Role.PROVIDER);
        assertThat(provider.getVerificationToken()).isNotBlank();

        // cannot log in before admin verification, even after email verification
        mockMvc.perform(get("/api/auth/verify-email").param("token", provider.getVerificationToken()))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/provider/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "self.provider@test.com", "password", password))))
                .andExpect(status().isForbidden());

        // admin verifies and activates the provider
        mockMvc.perform(post("/api/admin/providers/" + provider.getId() + "/verify")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.verified").value(true));

        login("/api/auth/provider/login", "self.provider@test.com", password);

        // a provider who never verified email still cannot log in after activation
        mockMvc.perform(post("/api/auth/provider/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "No Email Verify",
                                "email", "no.verify@test.com",
                                "phone", "+92 322 4445567",
                                "password", password))))
                .andExpect(status().isCreated());
        User unverified = userRepository.findByEmailIgnoreCase("no.verify@test.com").orElseThrow();
        mockMvc.perform(post("/api/admin/providers/" + unverified.getId() + "/verify")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/provider/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "no.verify@test.com", "password", password))))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------
    // admin creates a new provider
    // ------------------------------------------------------------------

    @Test
    void adminCanCreateProvider() throws Exception {
        ServiceCategory category = categoryRepository.save(new ServiceCategory(
                "Mechanic", "Mechanic assistance", new BigDecimal("1500.00"), 15, "mechanic"));
        User admin = createAdmin("admin.create@test.com");
        String adminToken = login("/api/auth/admin/login", admin.getEmail(), password);

        mockMvc.perform(post("/api/admin/providers")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "New Provider",
                                "email", "new.provider@test.com",
                                "phone", "+92 322 1112233",
                                "password", password,
                                "skills", "Mechanic • Towing",
                                "bio", "Newly onboarded provider"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PROVIDER"))
                .andExpect(jsonPath("$.email").value("new.provider@test.com"))
                .andExpect(jsonPath("$.active").value(true));

        User created = userRepository.findByEmailIgnoreCase("new.provider@test.com").orElseThrow();
        assertThat(created.getRole()).isEqualTo(Role.PROVIDER);
        assertThat(providerProfileRepository.findByUserId(created.getId())).isPresent();
        assertThat(providerServiceRepository.findByProviderId(created.getId())).hasSize(1);
        assertThat(providerServiceRepository.existsByProviderIdAndServiceCategoryIdAndActiveTrue(
                created.getId(), category.getId())).isTrue();

        // admin can toggle which services the provider offers
        mockMvc.perform(put("/api/admin/providers/" + created.getId() + "/services/" + category.getId())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("active", false, "customPrice", 1200))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // created provider can log in through the provider login
        String providerToken = login("/api/auth/provider/login", "new.provider@test.com", password);
        assertThat(providerToken).isNotBlank();

        // duplicate email rejected
        mockMvc.perform(post("/api/admin/providers")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Duplicate Provider",
                                "email", "new.provider@test.com",
                                "phone", "+92 322 1112233",
                                "password", password))))
                .andExpect(status().isConflict());

        // customers are not allowed to create providers
        User customer = createCustomer("customer.create@test.com");
        String customerToken = login("/api/auth/login", customer.getEmail(), password);
        mockMvc.perform(post("/api/admin/providers")
                        .header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Unauthorized Provider",
                                "email", "unauthorized.provider@test.com",
                                "phone", "+92 322 1112233",
                                "password", password))))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------
    // provider custom price is reflected in the customer catalog
    // ------------------------------------------------------------------

    @Test
    void providerCustomPriceReflectedInCustomerCatalog() throws Exception {
        TestData data = createBaseData(true);
        String customerToken = login("/api/auth/login", data.customer.getEmail(), password);
        String providerToken = login("/api/auth/provider/login", data.provider.getEmail(), password);

        mockMvc.perform(put("/api/provider/services/" + data.category.getId())
                        .header("Authorization", bearer(providerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("active", true, "customPrice", 1200))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/services").header("Authorization", bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + data.category.getId() + ")].basePrice").value(1200.0));

        mockMvc.perform(post("/api/customer/requests")
                        .header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "vehicleId", data.vehicle.getId(),
                                "serviceCategoryId", data.category.getId(),
                                "problemType", "ENGINE_PROBLEM",
                                "paymentMethod", "CASH",
                                "description", "Engine will not start.",
                                "address", "F-10 Markaz, Islamabad",
                                "latitude", 33.6938,
                                "longitude", 73.0651))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estimatedPrice").value(1200.0));
    }

    // ------------------------------------------------------------------
    // full customer -> provider workflow + earnings rules
    // ------------------------------------------------------------------

    @Test
    void fullRequestWorkflowWithPaymentAndReview() throws Exception {
        TestData data = createBaseData(true);

        String customerToken = login("/api/auth/login", data.customer.getEmail(), password);
        String providerToken = login("/api/auth/provider/login", data.provider.getEmail(), password);
        goOnline(providerToken);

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
        goOnline(firstToken);
        goOnline(secondToken);

        long requestId = createPendingRequest(customerToken, data);

        mockMvc.perform(post("/api/provider/requests/" + requestId + "/accept")
                        .header("Authorization", bearer(firstToken)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/provider/requests/" + requestId + "/accept")
                        .header("Authorization", bearer(secondToken)))
                .andExpect(status().isConflict());
    }

    // ------------------------------------------------------------------
    // offline providers cannot see or accept requests
    // ------------------------------------------------------------------

    @Test
    void offlineProvidersCannotSeeOrAcceptRequests() throws Exception {
        TestData data = createBaseData(true);
        String customerToken = login("/api/auth/login", data.customer.getEmail(), password);
        String providerToken = login("/api/auth/provider/login", data.provider.getEmail(), password);
        long requestId = createPendingRequest(customerToken, data);

        mockMvc.perform(get("/api/provider/requests/available").header("Authorization", bearer(providerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(post("/api/provider/requests/" + requestId + "/accept")
                        .header("Authorization", bearer(providerToken)))
                .andExpect(status().isConflict());

        goOnline(providerToken);

        mockMvc.perform(get("/api/provider/requests/available").header("Authorization", bearer(providerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(requestId));

        mockMvc.perform(post("/api/provider/requests/" + requestId + "/accept")
                        .header("Authorization", bearer(providerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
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
        goOnline(providerToken);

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

    private void goOnline(String token) throws Exception {
        mockMvc.perform(put("/api/provider/availability")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("online", true))))
                .andExpect(status().isOk());
    }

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
