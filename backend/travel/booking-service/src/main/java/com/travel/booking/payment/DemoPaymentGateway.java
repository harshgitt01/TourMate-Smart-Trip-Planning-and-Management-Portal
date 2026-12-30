package com.travel.booking.payment;

import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Simulated payments for local use. No money moves, and anyone can "pay". */
@Component
@ConditionalOnProperty(name = "app.payments.mode", havingValue = "demo")
public class DemoPaymentGateway implements PaymentGateway {

    private final Set<String> paid = ConcurrentHashMap.newKeySet();

    public DemoPaymentGateway() {
        LoggerFactory.getLogger(DemoPaymentGateway.class)
                .warn("PAYMENTS_MODE=demo: payments are simulated. Don't use this for real customers.");
    }

    @Override
    public String mode() {
        return "demo";
    }

    @Override
    public String create(Long bookingId, BigDecimal amount) {
        return "demo_" + bookingId;
    }

    @Override
    public String clientSecret(String paymentId) {
        return "";
    }

    @Override
    public void browserReportedPaid(String paymentId) {
        paid.add(paymentId);
    }

    @Override
    public boolean isPaid(String paymentId) {
        return paid.contains(paymentId);
    }

    @Override
    public void refundOrVoid(String paymentId) {
        paid.remove(paymentId);
    }
}
