package com.loanengine.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class LoanApplicationRequest {

    @NotBlank
    @Size(min = 2, max = 255)
    private String fullName;

    @NotNull
    @Past
    private LocalDate dateOfBirth;

    @NotBlank
    @Pattern(regexp = "[A-Z]{5}[0-9]{4}[A-Z]{1}", message = "Invalid PAN format")
    private String panNumber;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    @Pattern(regexp = "[6-9][0-9]{9}", message = "Invalid phone number")
    private String phone;

    private String addressLine1;
    private String city;
    private String state;

    @Pattern(regexp = "[1-9][0-9]{5}", message = "Invalid pincode")
    private String pincode;

    @NotBlank
    private String employmentType;

    private String employerName;

    @NotNull
    @Positive
    private BigDecimal monthlyIncome;

    @DecimalMin("0.0")
    private BigDecimal yearsEmployed;

    @NotBlank
    private String loanType;

    @NotNull
    @Positive
    @DecimalMax("50000000")
    private BigDecimal requestedAmount;

    @NotNull
    @Min(6)
    @Max(360)
    private Integer requestedTenureMonths;

    @Size(max = 500)
    private String purpose;

    @Valid
    private CreditProfileRequest creditProfile;

    private List<LiabilityRequest> liabilities;

    @Data
    public static class CreditProfileRequest {
        @NotNull
        @Min(300)
        @Max(900)
        private Integer creditScore;

        private String bureauName = "CIBIL";

        @Min(0)
        private Integer delinquentAccounts = 0;

        @Min(0)
        private Integer dpd30 = 0;

        @Min(0)
        private Integer dpd60 = 0;

        @Min(0)
        private Integer dpd90 = 0;

        @DecimalMin("0.0")
        @DecimalMax("100.0")
        private BigDecimal creditUtilizationPct = BigDecimal.ZERO;

        @Min(0)
        private Integer enquiries6months = 0;

        @DecimalMin("0.0")
        private BigDecimal totalOutstandingDebt = BigDecimal.ZERO;
    }

    @Data
    public static class LiabilityRequest {
        @NotBlank
        private String liabilityType;

        private String lenderName;

        @DecimalMin("0.0")
        private BigDecimal outstandingAmount = BigDecimal.ZERO;

        @DecimalMin("0.0")
        private BigDecimal monthlyEmi = BigDecimal.ZERO;

        private Integer remainingTenureMonths;
    }
}
