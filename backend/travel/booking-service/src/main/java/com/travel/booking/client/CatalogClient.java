package com.travel.booking.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Map;

/** Asks catalog-service to hold or return seats. The price always comes from here, never from the browser. */
@Component
public class CatalogClient {

    public record DestinationInfo(String name) {
    }

    public record PackageInfo(Long id, String packageName, String duration, BigDecimal price,
                              Integer availableSlots, DestinationInfo destination) {
    }

    private static final Logger log = LoggerFactory.getLogger(CatalogClient.class);

    private final RestClient client;

    public CatalogClient(RestClient.Builder builder,
                         @Value("${app.catalog-url}") String url,
                         @Value("${app.internal-key}") String internalKey) {
        this.client = builder.baseUrl(url).defaultHeader("X-Internal-Key", internalKey).build();
    }

    public PackageInfo reserve(Long packageId, int seats) {
        try {
            return client.post()
                    .uri("/internal/packages/{id}/reserve?seats={seats}", packageId, seats)
                    .retrieve()
                    .body(PackageInfo.class);
        } catch (HttpClientErrorException.Conflict | HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(e.getStatusCode(), messageFrom(e));
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    public void release(Long packageId, int seats) {
        try {
            client.post()
                    .uri("/internal/packages/{id}/release?seats={seats}", packageId, seats)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    private static String messageFrom(HttpClientErrorException e) {
        Map<?, ?> body = e.getResponseBodyAs(Map.class);
        Object message = body == null ? null : body.get("message");
        return message == null ? "This package can't be booked right now." : message.toString();
    }

    private static ResponseStatusException unavailable(RestClientException e) {
        log.error("catalog-service call failed", e);
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Seat availability can't be checked right now. Try again in a minute.");
    }
}
