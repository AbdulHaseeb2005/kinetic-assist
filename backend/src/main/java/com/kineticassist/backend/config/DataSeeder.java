package com.kineticassist.backend.config;

import com.kineticassist.backend.entity.*;
import com.kineticassist.backend.enums.*;
import com.kineticassist.backend.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Demo data is inserted only when:
 *  - app.seed.enabled = true (APP_SEED_ENABLED)
 *  - DEMO_PASSWORD is set
 *  - the users table is empty
 * It never overwrites real data and never hardcodes a password.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final ProviderProfileRepository providerProfileRepository;
    private final ProviderAvailabilityRepository availabilityRepository;
    private final ProviderServiceRepository providerServiceRepository;
    private final ServiceRequestRepository requestRepository;
    private final RequestStatusHistoryRepository historyRepository;
    private final PaymentRepository paymentRepository;
    private final ReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:false}")
    private boolean seedEnabled;

    @Value("${app.seed.demo-password:}")
    private String demoPassword;

    public DataSeeder(UserRepository userRepository,
                      VehicleRepository vehicleRepository,
                      ServiceCategoryRepository categoryRepository,
                      ProviderProfileRepository providerProfileRepository,
                      ProviderAvailabilityRepository availabilityRepository,
                      ProviderServiceRepository providerServiceRepository,
                      ServiceRequestRepository requestRepository,
                      RequestStatusHistoryRepository historyRepository,
                      PaymentRepository paymentRepository,
                      ReviewRepository reviewRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.categoryRepository = categoryRepository;
        this.providerProfileRepository = providerProfileRepository;
        this.availabilityRepository = availabilityRepository;
        this.providerServiceRepository = providerServiceRepository;
        this.requestRepository = requestRepository;
        this.historyRepository = historyRepository;
        this.paymentRepository = paymentRepository;
        this.reviewRepository = reviewRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedEnabled) {
            log.info("Demo seeding is disabled (APP_SEED_ENABLED=false)");
            return;
        }
        if (demoPassword == null || demoPassword.isBlank()) {
            log.warn("Demo seeding skipped: DEMO_PASSWORD is not set");
            return;
        }
        if (userRepository.count() > 0) {
            log.info("Demo seeding skipped: users table is not empty");
            return;
        }

        String hash = passwordEncoder.encode(demoPassword);

        ServiceCategory mechanic = categoryRepository.save(new ServiceCategory(
                "Mechanic Assistance", "Engine, radiator, brakes and on-spot fixes",
                new BigDecimal("1500.00"), 15, "mechanic"));
        ServiceCategory towing = categoryRepository.save(new ServiceCategory(
                "Towing Service", "Flatbed and wheel-lift safe vehicle transport",
                new BigDecimal("2500.00"), 25, "towing"));
        ServiceCategory tyre = categoryRepository.save(new ServiceCategory(
                "Flat-Tyre Assistance", "Puncture repair or spare tyre installation on spot",
                new BigDecimal("800.00"), 20, "tyre"));
        ServiceCategory battery = categoryRepository.save(new ServiceCategory(
                "Battery Jump-Start", "Instant jump-start cables and 12V health diagnosis",
                new BigDecimal("1000.00"), 15, "battery"));
        ServiceCategory fuel = categoryRepository.save(new ServiceCategory(
                "Emergency Fuel", "Emergency 5L petrol or diesel delivered to your spot",
                new BigDecimal("1200.00"), 20, "fuel"));

        User admin = userRepository.save(new User(
                "Haseeb Admin", "admin.dispatch@roadside-assist.pk", "+92 300 0000000", hash, Role.ADMIN));

        User haseeb = userRepository.save(new User(
                "Haseeb Yasir", "haseeb@example.com", "+92 300 1234567", hash, Role.CUSTOMER));
        User ahmed = userRepository.save(new User(
                "Ahmed Khan", "ahmed@example.com", "+92 301 1112233", hash, Role.CUSTOMER));
        User ayesha = userRepository.save(new User(
                "Ayesha Malik", "ayesha@example.com", "+92 303 5556677", hash, Role.CUSTOMER));

        User ali = userRepository.save(new User(
                "Ali Raza", "ali.raza@provider.quickassist.pk", "+92 321 4455667", hash, Role.PROVIDER));
        User bilal = userRepository.save(new User(
                "Bilal Ahmed", "bilal.ahmed@provider.quickassist.pk", "+92 322 5566778", hash, Role.PROVIDER));
        User usman = userRepository.save(new User(
                "Usman Malik", "usman.malik@provider.quickassist.pk", "+92 323 6677889", hash, Role.PROVIDER));

        seedProvider(ali, "Mechanic • Battery Jump-Start", "Senior roadside mechanic", 4.9, 320, true, 33.6938, 73.0651);
        seedProvider(bilal, "Flatbed Towing • Winch", "Heavy recovery specialist", 4.7, 214, true, 33.6712, 73.0175);
        seedProvider(usman, "Mechanic • Tyre Puncture", "Mobile workshop technician", 4.5, 96, true, 33.7002, 73.0362);

        linkServices(ali, List.of(mechanic, battery, fuel));
        linkServices(bilal, List.of(towing, tyre));
        linkServices(usman, List.of(mechanic, tyre));

        Vehicle corolla = vehicleRepository.save(new Vehicle(
                haseeb, "Toyota", "Corolla", 2022, "LEA-1234", "Pearl White", true));
        Vehicle civic = vehicleRepository.save(new Vehicle(
                ahmed, "Honda", "Civic", 2021, "ICT-5678", "Grey", true));
        Vehicle alto = vehicleRepository.save(new Vehicle(
                ayesha, "Suzuki", "Alto", 2023, "ICT-9012", "Silver", true));

        // 1) Completed + PAID (counts toward earnings)
        ServiceRequest completedPaid = seedRequest(haseeb, corolla, mechanic, ali, RequestStatus.COMPLETED,
                ProblemType.ENGINE_PROBLEM, "My car stopped while driving. The engine is not starting and there is light smoke under the hood.",
                "F-10 Markaz, Islamabad", 33.6938, 73.0651, PaymentMethod.ONLINE_DEMO, 26, 2);
        Payment paid = new Payment(completedPaid, new BigDecimal("1500.00"), PaymentMethod.ONLINE_DEMO);
        paid.setStatus(PaymentStatus.PAID);
        paid.setPaidAt(Instant.now().minus(2, ChronoUnit.DAYS));
        paymentRepository.save(paid);
        reviewRepository.save(new Review(completedPaid, haseeb, ali, 5,
                "Fast arrival and very clear explanation. Back on the road quickly.", "Professional Service,Quick Response"));

        // 2) Completed + PENDING cash (does NOT count toward earnings)
        ServiceRequest completedPending = seedRequest(ahmed, civic, towing, bilal, RequestStatus.COMPLETED,
                ProblemType.OTHER, "Car needed a flatbed tow to the nearest workshop.",
                "G-11 Signal, Islamabad", 33.6844, 73.0479, PaymentMethod.CASH, 5, 1);
        paymentRepository.save(new Payment(completedPending, new BigDecimal("2500.00"), PaymentMethod.CASH));

        // 3) Pending and unassigned (admin can assign / providers can accept)
        seedRequest(ayesha, alto, battery, null, RequestStatus.PENDING,
                ProblemType.BATTERY_DEAD, "Battery is completely dead after parking overnight. Need a jump start.",
                "Blue Area, Jinnah Avenue, Islamabad", 33.7150, 73.0700, PaymentMethod.CASH, 1, 0);

        // 4) Accepted and assigned (provider can move it forward)
        seedRequest(haseeb, corolla, tyre, usman, RequestStatus.ACCEPTED,
                ProblemType.FLAT_TIRE, "Front left tyre is flat. Spare is available in the boot.",
                "F-8 Kuchnar Road, Islamabad", 33.7100, 73.0550, PaymentMethod.CASH, 0, 0);

        // 5) Arrived (ready to complete)
        seedRequest(ahmed, civic, battery, ali, RequestStatus.ARRIVED,
                ProblemType.BATTERY_DEAD, "Jump start needed in the shopping plaza parking area.",
                "Centaurus Mall, Islamabad", 33.7075, 73.0495, PaymentMethod.ONLINE_DEMO, 0, 0);

        updateProfileStats(ali, 4.9, 320);
        updateProfileStats(bilal, 4.7, 214);
        updateProfileStats(usman, 4.5, 97);

        log.info("Demo data created: admin={}, customers=3, providers=3, services=5", admin.getEmail());
        log.info("Demo account emails are listed in documentation/DEMO_ACCOUNTS.md (password from DEMO_PASSWORD)");
    }

    private void seedProvider(User provider, String skills, String bio, double rating, int jobs,
                              boolean online, double lat, double lng) {
        ProviderProfile profile = providerProfileRepository.save(new ProviderProfile(provider, skills, bio));
        profile.setRating(rating);
        profile.setTotalJobs(jobs);
        profile.setVerified(true);
        providerProfileRepository.save(profile);

        ProviderAvailability availability = availabilityRepository.save(new ProviderAvailability(provider));
        availability.setOnline(online);
        availability.setLatitude(lat);
        availability.setLongitude(lng);
        availabilityRepository.save(availability);
    }

    private void linkServices(User provider, List<ServiceCategory> categories) {
        for (ServiceCategory category : categories) {
            providerServiceRepository.save(new ProviderService(provider, category));
        }
    }

    private void updateProfileStats(User provider, double rating, int jobs) {
        providerProfileRepository.findByUserId(provider.getId()).ifPresent(profile -> {
            profile.setRating(rating);
            profile.setTotalJobs(jobs);
            providerProfileRepository.save(profile);
        });
    }

    private ServiceRequest seedRequest(User customer, Vehicle vehicle, ServiceCategory category, User provider,
                                       RequestStatus finalStatus, ProblemType problemType, String description,
                                       String address, double lat, double lng, PaymentMethod paymentMethod,
                                       int daysAgo, int acceptedHoursAgo) {
        Instant created = Instant.now().minus(daysAgo, ChronoUnit.DAYS);
        ServiceRequest request = new ServiceRequest();
        request.setCustomer(customer);
        request.setVehicle(vehicle);
        request.setServiceCategory(category);
        request.setProvider(provider);
        request.setStatus(finalStatus);
        request.setProblemType(problemType);
        request.setPaymentMethod(paymentMethod);
        request.setDescription(description);
        request.setAddress(address);
        request.setLandmark(address);
        request.setLatitude(lat);
        request.setLongitude(lng);
        request.setEstimatedPrice(category.getBasePrice());
        request.setCreatedAt(created);
        if (provider != null) {
            request.setAcceptedAt(created.plus(acceptedHoursAgo, ChronoUnit.HOURS));
        }
        request = requestRepository.save(request);

        addHistory(request, RequestStatus.PENDING, customer, "Request submitted", created);
        if (finalStatus == RequestStatus.REJECTED) {
            addHistory(request, RequestStatus.REJECTED, provider, "Declined by provider", created.plus(10, ChronoUnit.MINUTES));
        }
        if (finalStatus == RequestStatus.CANCELLED) {
            addHistory(request, RequestStatus.CANCELLED, customer, "Cancelled by customer", created.plus(15, ChronoUnit.MINUTES));
        }
        boolean reachedAccepted = finalStatus == RequestStatus.ACCEPTED
                || finalStatus == RequestStatus.ON_THE_WAY
                || finalStatus == RequestStatus.ARRIVED
                || finalStatus == RequestStatus.COMPLETED;
        if (reachedAccepted) {
            addHistory(request, RequestStatus.ACCEPTED, provider, "Accepted by provider", created.plus(acceptedHoursAgo, ChronoUnit.HOURS));
        }
        if (finalStatus == RequestStatus.ON_THE_WAY || finalStatus == RequestStatus.ARRIVED
                || finalStatus == RequestStatus.COMPLETED) {
            addHistory(request, RequestStatus.ON_THE_WAY, provider, "Provider is on the way",
                    created.plus(acceptedHoursAgo + 1, ChronoUnit.HOURS));
        }
        if (finalStatus == RequestStatus.ARRIVED || finalStatus == RequestStatus.COMPLETED) {
            addHistory(request, RequestStatus.ARRIVED, provider, "Provider arrived",
                    created.plus(acceptedHoursAgo + 2, ChronoUnit.HOURS));
        }
        if (finalStatus == RequestStatus.COMPLETED) {
            Instant completed = created.plus(acceptedHoursAgo + 3, ChronoUnit.HOURS);
            addHistory(request, RequestStatus.COMPLETED, provider, "Service completed", completed);
            request.setCompletedAt(completed);
            request.setFinalPrice(category.getBasePrice());
            requestRepository.save(request);
        }
        return request;
    }

    private void addHistory(ServiceRequest request, RequestStatus status, User actor, String note, Instant at) {
        RequestStatusHistory history = new RequestStatusHistory(request, status, actor, note);
        history.setCreatedAt(at);
        historyRepository.save(history);
    }
}
