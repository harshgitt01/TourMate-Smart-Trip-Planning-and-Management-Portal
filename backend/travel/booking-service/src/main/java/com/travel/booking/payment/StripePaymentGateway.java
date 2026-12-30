package com.travel.booking.payment;

import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.net.RequestOptions;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@Component
@ConditionalOnProperty(name = "app.payments.mode", havingValue = "stripe", matchIfMissing = true)
public class StripePaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(StripePaymentGateway.class);

    private final String apiKey;

    public StripePaymentGateway(@Value("${app.payments.stripe-key:}") String apiKey) {
        Assert.hasText(apiKey, "Set STRIPE_SECRET_KEY, or set PAYMENTS_MODE=demo to simulate payments");
        this.apiKey = apiKey;
    }

    @Override
    public String mode() {
        return "stripe";
    }

    @Override
    public String create(Long bookingId, BigDecimal amount) {
        return call(() -> PaymentIntent.create(
                PaymentIntentCreateParams.builder()
                        // Stripe counts in paise. longValueExact fails rather than dropping a fraction.
                        .setAmount(amount.movePointRight(2).longValueExact())
                        .setCurrency("inr")
                        .putMetadata("bookingId", bookingId.toString())
                        .setAutomaticPaymentMethods(PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                .setEnabled(true).build())
                        .build(),
                options()).getId());
    }

    @Override
    public String clientSecret(String paymentId) {
        return call(() -> PaymentIntent.retrieve(paymentId, options()).getClientSecret());
    }

    @Override
    public boolean isPaid(String paymentId) {
        return call(() -> "succeeded".equals(PaymentIntent.retrieve(paymentId, options()).getStatus()));
    }

    @Override
    public void refundOrVoid(String paymentId) {
        call(() -> {
            PaymentIntent intent = PaymentIntent.retrieve(paymentId, options());
            if ("succeeded".equals(intent.getStatus())) {
                refund(paymentId);
            } else if (!"canceled".equals(intent.getStatus())) {
                intent.cancel(options());
            }
            return null;
        });
    }

    private void refund(String paymentId) throws StripeException {
        try {
            Refund.create(RefundCreateParams.builder().setPaymentIntent(paymentId).build(),
                    RequestOptions.builder().setApiKey(apiKey)
                            .setIdempotencyKey("refund-" + paymentId).build());
        } catch (StripeException e) {
            if (!"charge_already_refunded".equals(e.getCode())) {
                throw e;
            }
        }
    }

    private RequestOptions options() {
        return RequestOptions.builder().setApiKey(apiKey).build();
    }

    private interface StripeCall<T> {
        T run() throws StripeException;
    }

    private static <T> T call(StripeCall<T> action) {
        try {
            return action.run();
        } catch (StripeException e) {
            log.error("Stripe request failed", e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The payment provider didn't respond as expected. Try again in a minute.");
        }
    }
}
