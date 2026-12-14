package com.foodslot.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

/** Failed login attempts per IP address (database-backed rate limiter). */
@Entity
@Table(name = "login_attempts")
public class LoginAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "ip_address", nullable = false, length = 45)
    private String ipAddress;

    @Column(name = "attempted_at", nullable = false)
    private LocalDateTime attemptedAt;

    public LoginAttempt() { }

    public LoginAttempt(String ipAddress, LocalDateTime attemptedAt) {
        this.ipAddress = ipAddress;
        this.attemptedAt = attemptedAt;
    }

        public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public LocalDateTime getAttemptedAt() { return attemptedAt; }
    public void setAttemptedAt(LocalDateTime attemptedAt) { this.attemptedAt = attemptedAt; }
}
