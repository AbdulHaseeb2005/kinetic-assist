package com.kineticassist.backend.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "provider_profiles", uniqueConstraints = {
        @UniqueConstraint(name = "uk_provider_profiles_user", columnNames = "user_id")
})
public class ProviderProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "skills", length = 300)
    private String skills;

    @Column(name = "bio", length = 500)
    private String bio;

    @Column(name = "rating", nullable = false)
    private Double rating = 0.0;

    @Column(name = "total_jobs", nullable = false)
    private Integer totalJobs = 0;

    @Column(name = "verified", nullable = false)
    private boolean verified;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public ProviderProfile() {
    }

    public ProviderProfile(User user, String skills, String bio) {
        this.user = user;
        this.skills = skills;
        this.bio = bio;
        this.rating = 0.0;
        this.totalJobs = 0;
        this.verified = true;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public Double getRating() {
        return rating;
    }

    public void setRating(Double rating) {
        this.rating = rating;
    }

    public Integer getTotalJobs() {
        return totalJobs;
    }

    public void setTotalJobs(Integer totalJobs) {
        this.totalJobs = totalJobs;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
