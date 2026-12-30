package com.travel.catalog.controller;

import com.travel.catalog.entity.Destination;
import com.travel.catalog.service.CatalogService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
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

import java.util.List;

/** Reading is public. Everything else needs an admin (see SecurityConfig). */
@RestController
@RequestMapping("/api/destinations")
public class DestinationController {

    public record DestinationRequest(
            @NotBlank(message = "Enter a name.") @Size(max = 255) String name,
            @NotBlank(message = "Enter a country.") @Size(max = 255) String country,
            @NotBlank(message = "Enter a region.") @Size(max = 255) String location,
            @NotBlank(message = "Enter a description.") @Size(max = 2000) String description) {
    }

    private final CatalogService service;

    public DestinationController(CatalogService service) {
        this.service = service;
    }

    @GetMapping
    public List<Destination> all() {
        return service.allDestinations();
    }

    @GetMapping("/{id}")
    public Destination one(@PathVariable Long id) {
        return service.destination(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Destination create(@Valid @RequestBody DestinationRequest request) {
        return service.saveDestination(null, request);
    }

    @PutMapping("/{id}")
    public Destination update(@PathVariable Long id, @Valid @RequestBody DestinationRequest request) {
        return service.saveDestination(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deleteDestination(id);
    }
}
