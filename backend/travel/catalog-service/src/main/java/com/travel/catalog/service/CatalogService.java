package com.travel.catalog.service;

import com.travel.catalog.controller.DestinationController.DestinationRequest;
import com.travel.catalog.controller.TourPackageController.PackageRequest;
import com.travel.catalog.entity.Destination;
import com.travel.catalog.entity.TourPackage;
import com.travel.catalog.repository.DestinationRepository;
import com.travel.catalog.repository.TourPackageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CatalogService {

    private final DestinationRepository destinations;
    private final TourPackageRepository packages;

    public CatalogService(DestinationRepository destinations, TourPackageRepository packages) {
        this.destinations = destinations;
        this.packages = packages;
    }

    public List<Destination> allDestinations() {
        return destinations.findAll();
    }

    public Destination destination(Long id) {
        return destinations.findById(id).orElseThrow(() -> notFound("That destination doesn't exist."));
    }

    @Transactional
    public Destination saveDestination(Long id, DestinationRequest request) {
        Destination d = id == null ? new Destination() : destination(id);
        d.setName(request.name().trim());
        d.setCountry(request.country().trim());
        d.setLocation(request.location().trim());
        d.setDescription(request.description().trim());
        return destinations.save(d);
    }

    @Transactional
    public void deleteDestination(Long id) {
        destinations.delete(destination(id));
    }

    public List<TourPackage> allPackages() {
        return packages.findAll();
    }

    public List<TourPackage> packagesFor(Long destinationId) {
        return packages.findByDestinationId(destinationId);
    }

    public TourPackage tourPackage(Long id) {
        return packages.findById(id).orElseThrow(() -> notFound("That package doesn't exist."));
    }

    @Transactional
    public TourPackage savePackage(Long id, PackageRequest request) {
        TourPackage p = id == null ? new TourPackage() : tourPackage(id);
        p.setPackageName(request.packageName().trim());
        p.setDuration(request.duration().trim());
        p.setDescription(request.description());
        p.setPrice(request.price());
        p.setAvailableSlots(request.availableSlots());
        p.setDestination(destination(request.destinationId()));
        return packages.save(p);
    }

    @Transactional
    public void deletePackage(Long id) {
        packages.delete(tourPackage(id));
    }

    @Transactional
    public TourPackage reserve(Long id, int seats) {
        requirePositive(seats);
        if (packages.reserve(id, seats) == 0) {
            int left = tourPackage(id).getAvailableSlots();
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    left <= 0 ? "This package is sold out." : "Only " + left + " seats are left on this package.");
        }
        return tourPackage(id);
    }

    /** Does nothing if the package has since been deleted. */
    @Transactional
    public void release(Long id, int seats) {
        requirePositive(seats);
        packages.release(id, seats);
    }

    private static void requirePositive(int seats) {
        if (seats < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seats must be at least 1.");
        }
    }

    private static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
