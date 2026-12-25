package com.insurance.payout.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "payouts")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private String payoutReference;

    @NotNull
    @Column(nullable = false)
    private Long claimId;

    @NotNull
    @Column(nullable = false)
    private Long customerId;

    @NotNull
    @Column(nullable = false)
    private Long policyId;

    @NotNull
    @DecimalMin("0.01")
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal approvedAmount;

    @NotNull
    @DecimalMin("0.01")
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal payoutAmount;

    @NotBlank
    @Column(nullable = false, length = 3)
    private String currency;

    @NotBlank
    @Column(nullable = false)
    private String paymentMethod;

    @NotBlank
    @Column(nullable = false)
    private String paymentDestinationReference;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PayoutStatus payoutStatus;

    private String transactionReference;

    private String failureReason;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    private LocalDateTime processedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.payoutStatus == null) {
            this.payoutStatus = PayoutStatus.INITIATED;
        }
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
