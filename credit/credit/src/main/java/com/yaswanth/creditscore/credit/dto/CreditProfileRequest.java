package com.yaswanth.creditscore.credit.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;

public class CreditProfileRequest {
    @NotNull
    @Min(0)
    @Max(1200)
    private Integer onTimePayments;
    @NotNull
    @Min(0)
    @Max(1200)
    private Integer latePayments;
    @NotNull
    @DecimalMin("0.0")
    @DecimalMax("100.0")
    private Double creditUtilization;
    @NotNull
    @Min(0)
    @Max(1200)
    private Integer accountAgeMonths;

    public Integer getOnTimePayments() { return onTimePayments; }
    public void setOnTimePayments(Integer onTimePayments) { this.onTimePayments = onTimePayments; }
    public Integer getLatePayments() { return latePayments; }
    public void setLatePayments(Integer latePayments) { this.latePayments = latePayments; }
    public Double getCreditUtilization() { return creditUtilization; }
    public void setCreditUtilization(Double creditUtilization) { this.creditUtilization = creditUtilization; }
    public Integer getAccountAgeMonths() { return accountAgeMonths; }
    public void setAccountAgeMonths(Integer accountAgeMonths) { this.accountAgeMonths = accountAgeMonths; }
}
