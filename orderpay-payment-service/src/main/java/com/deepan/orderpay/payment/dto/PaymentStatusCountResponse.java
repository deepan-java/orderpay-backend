package com.deepan.orderpay.payment.dto;

public class PaymentStatusCountResponse {

    private long successfulPayments;
    private long failedPayments;

    public PaymentStatusCountResponse() {
    }

    public PaymentStatusCountResponse(
            long successfulPayments,
            long failedPayments) {
        this.successfulPayments = successfulPayments;
        this.failedPayments = failedPayments;
    }

    public long getSuccessfulPayments() {
        return successfulPayments;
    }

    public void setSuccessfulPayments(long successfulPayments) {
        this.successfulPayments = successfulPayments;
    }

    public long getFailedPayments() {
        return failedPayments;
    }

    public void setFailedPayments(long failedPayments) {
        this.failedPayments = failedPayments;
    }
}