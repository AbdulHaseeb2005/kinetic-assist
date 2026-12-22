package com.kineticassist.backend;

import com.kineticassist.backend.entity.ServiceRequest;
import com.kineticassist.backend.entity.User;
import com.kineticassist.backend.enums.PaymentStatus;
import com.kineticassist.backend.enums.RequestStatus;
import com.kineticassist.backend.enums.Role;
import com.kineticassist.backend.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.seed.enabled=true",
        "app.seed.demo-password=SeedPass123!"
})
class DemoDataSeederTest {

    @Autowired UserRepository userRepository;
    @Autowired ServiceCategoryRepository categoryRepository;
    @Autowired ProviderServiceRepository providerServiceRepository;
    @Autowired ServiceRequestRepository requestRepository;
    @Autowired PaymentRepository paymentRepository;
    @Autowired ReviewRepository reviewRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    void demoDataIsSeededAndEarningsRuleHolds() {
        assertThat(userRepository.count()).isEqualTo(7);
        assertThat(categoryRepository.count()).isEqualTo(5);
        assertThat(providerServiceRepository.count()).isEqualTo(7);

        User ali = userRepository.findByEmailIgnoreCase("ali.raza@provider.quickassist.pk").orElseThrow();
        assertThat(ali.getRole()).isEqualTo(Role.PROVIDER);
        assertThat(passwordEncoder.matches("SeedPass123!", ali.getPasswordHash())).isTrue();

        List<ServiceRequest> requests = requestRepository.findAll();
        assertThat(requests).hasSize(5);
        assertThat(requests.stream().filter(r -> r.getStatus() == RequestStatus.COMPLETED).count()).isEqualTo(2);

        long paid = paymentRepository.findAll().stream()
                .filter(p -> p.getStatus() == PaymentStatus.PAID).count();
        long pending = paymentRepository.findAll().stream()
                .filter(p -> p.getStatus() == PaymentStatus.PENDING).count();
        assertThat(paid).isEqualTo(1);
        assertThat(pending).isEqualTo(1);

        // Only the COMPLETED + PAID request contributes to Ali's earnings.
        assertThat(paymentRepository.sumEarnedByProvider(ali.getId()))
                .isEqualByComparingTo(new BigDecimal("1500.00"));
        assertThat(reviewRepository.count()).isEqualTo(1);
    }
}
