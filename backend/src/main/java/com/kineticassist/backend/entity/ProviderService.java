package com.kineticassist.backend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Links a service provider to a service category they offer.
 * This is what makes "Manage Services", request matching and admin assignment work.
 */
@Entity
@Table(name = "provider_services", uniqueConstraints = {
        @UniqueConstraint(name = "uk_provider_service", columnNames = {"provider_id", "service_category_id"})
})
public class ProviderService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provider_id", nullable = false)
    private User provider;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_category_id", nullable = false)
    private ServiceCategory serviceCategory;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "custom_price", precision = 10, scale = 2)
    private BigDecimal customPrice;

    public ProviderService() {
    }

    public ProviderService(User provider, ServiceCategory serviceCategory) {
        this.provider = provider;
        this.serviceCategory = serviceCategory;
        this.active = true;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getProvider() {
        return provider;
    }

    public void setProvider(User provider) {
        this.provider = provider;
    }

    public ServiceCategory getServiceCategory() {
        return serviceCategory;
    }

    public void setServiceCategory(ServiceCategory serviceCategory) {
        this.serviceCategory = serviceCategory;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public BigDecimal getCustomPrice() {
        return customPrice;
    }

    public void setCustomPrice(BigDecimal customPrice) {
        this.customPrice = customPrice;
    }
}
