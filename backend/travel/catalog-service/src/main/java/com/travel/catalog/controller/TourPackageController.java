package com.travel.catalog.controller;

import com.travel.catalog.entity.TourPackage;
import com.travel.catalog.service.CatalogService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/** Reading is public. Everything else needs an admin (see SecurityConfig). */
@RestController
@RequestMapping("/api/packages")
public class TourPackageController {

    public record PackageRequest(
            @NotBlank(message = "Enter a package name.") @Size(max = 255) String packageName,
            @NotBlank(message = "Enter a duration.") @Size(max = 255) String duration,
            @Size(max = 2000) String description,
            @NotNull(message = "Enter a price.")
            @DecimalMin(value = "1", message = "Price must be at least ₹1.")
            @Digits(integer = 8, fraction = 2, message = "Enter a price with up to 2 decimals.") BigDecimal price,
            @NotNull(message = "Enter the seats available.")
            @Min(value = 0, message = "Seats can't be negative.") Integer availableSlots,
            @NotNull(message = "Choose a destination.") Long destinationId) {
    }

    private final CatalogService service;

    public TourPackageController(CatalogService service) {
        this.service = service;
    }

    @GetMapping
    public List<TourPackage> all() {
        return service.allPackages();
    }

    @GetMapping("/destination/{destinationId}")
    public List<TourPackage> forDestination(@PathVariable Long destinationId) {
        return service.packagesFor(destinationId);
    }

    @GetMapping("/{id}")
    public TourPackage one(@PathVariable Long id) {
        return service.tourPackage(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TourPackage create(@Valid @RequestBody PackageRequest request) {
        return service.savePackage(null, request);
    }

    @PutMapping("/{id}")
    public TourPackage update(@PathVariable Long id, @Valid @RequestBody PackageRequest request) {
        return service.savePackage(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deletePackage(id);
    }
}
