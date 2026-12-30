package com.travel.catalog.controller;

import com.travel.catalog.entity.TourPackage;
import com.travel.catalog.service.CatalogService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.util.Assert;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Seat changes, for booking-service only. The gateway doesn't route /internal, and callers need the key. */
@RestController
@RequestMapping("/internal/packages/{id}")
public class InventoryController {

    private final CatalogService service;
    private final byte[] internalKey;

    public InventoryController(CatalogService service, @Value("${app.internal-key}") String internalKey) {
        Assert.hasText(internalKey, "INTERNAL_API_KEY must be set");
        this.service = service;
        this.internalKey = internalKey.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/reserve")
    public TourPackage reserve(@PathVariable Long id, @RequestParam int seats,
                               @RequestHeader(value = "X-Internal-Key", defaultValue = "") String key) {
        checkKey(key);
        return service.reserve(id, seats);
    }

    @PostMapping("/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@PathVariable Long id, @RequestParam int seats,
                        @RequestHeader(value = "X-Internal-Key", defaultValue = "") String key) {
        checkKey(key);
        service.release(id, seats);
    }

    private void checkKey(String key) {
        if (!MessageDigest.isEqual(internalKey, key.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You don't have access to this.");
        }
    }
}
