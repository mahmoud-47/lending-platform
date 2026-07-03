package com.lendingplatform.customer.domain;

import com.lendingplatform.customer.common.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "customers")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Customer extends Auditable {

    @Id
    private UUID id;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, unique = true)
    private String phone;

    @Column(name = "national_id", nullable = false, unique = true)
    private String nationalId;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    private String address;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CustomerStatus status = CustomerStatus.ACTIVE;

    @Column(name = "loan_limit", nullable = false)
    private BigDecimal loanLimit;

    // 1-28 only, so the day is valid in every month without ever needing calendar clamping.
    @Min(1)
    @Max(28)
    @Column(name = "consolidated_billing_day")
    private Integer consolidatedBillingDay;

    @Version
    @Column(name = "version")
    private Long version;

    public Customer(
            String firstName,
            String lastName,
            String email,
            String phone,
            String nationalId,
            LocalDate dateOfBirth,
            String address,
            BigDecimal loanLimit) {
        this.id = UUID.randomUUID();
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.nationalId = nationalId;
        this.dateOfBirth = dateOfBirth;
        this.address = address;
        this.loanLimit = loanLimit;
    }

    public boolean isActive() {
        return status == CustomerStatus.ACTIVE;
    }
}
