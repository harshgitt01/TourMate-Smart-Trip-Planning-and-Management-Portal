package com.travel.booking.payment;

import java.math.BigDecimal;

/** The payment provider. Chosen with app.payments.mode. */
public interface PaymentGateway {

    /** "stripe" or "demo". The browser uses this to show the right checkout. */
    String mode();

    /** Starts a payment for a fixed amount and returns its id. */
    String create(Long bookingId, BigDecimal amount);

    /** The secret the browser needs to finish the payment, or an empty string if it needs none. */
    String clientSecret(String paymentId);

    /** Called when the browser says it has paid. Real providers ignore this and rely on isPaid. */
    default void browserReportedPaid(String paymentId) {
    }

    /** Asks the provider whether the money arrived. */
    boolean isPaid(String paymentId);

    /** Refunds a completed payment, or closes an unfinished one so it can't be paid later. */
    void refundOrVoid(String paymentId);
}
