package com.travel.catalog.config;

import com.travel.catalog.entity.Destination;
import com.travel.catalog.entity.TourPackage;
import com.travel.catalog.repository.DestinationRepository;
import com.travel.catalog.repository.TourPackageRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Fills an empty catalog with sample trips so a fresh install has something to show. */
@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private final DestinationRepository destinations;
    private final TourPackageRepository packages;

    public DemoDataSeeder(DestinationRepository destinations, TourPackageRepository packages) {
        this.destinations = destinations;
        this.packages = packages;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (destinations.count() > 0) {
            return;
        }
        Destination jaipur = destination("Jaipur", "India", "Rajasthan",
                "Hill forts, block-print workshops and long lunches in the old walled city.");
        tour(jaipur, "Forts and bazaars", "3 days", "Amber Fort, the City Palace and a guided walk through Johari Bazaar.", "14500", 20);
        tour(jaipur, "Jaipur and Ranthambore", "5 days", "Two days in the city, then two safari drives in Ranthambore.", "32000", 12);

        Destination munnar = destination("Munnar", "India", "Kerala",
                "Tea gardens at 1,600 metres, with cool mornings and quiet walking trails.");
        tour(munnar, "Tea country walks", "4 days", "Guided estate walks, a tasting session and a day at Eravikulam.", "18900", 16);

        Destination leh = destination("Leh", "India", "Ladakh",
                "High desert, monasteries and some of the highest motorable roads anywhere.");
        tour(leh, "Leh and Pangong", "7 days", "Two rest days to acclimatise, then Nubra Valley and Pangong Lake.", "46500", 10);

        Destination kyoto = destination("Kyoto", "Japan", "Kansai",
                "Temple gardens, wooden townhouses and trains that make day trips easy.");
        tour(kyoto, "Temples and gardens", "6 days", "Fushimi Inari at dawn, Arashiyama, and a day trip to Nara.", "128000", 8);

        Destination hanoi = destination("Hanoi", "Vietnam", "Red River Delta",
                "Street food, French-era streets and the limestone bays to the east.");
        tour(hanoi, "Hanoi and Ha Long Bay", "5 days", "Old Quarter food walk and a night on the bay.", "58000", 14);
    }

    private Destination destination(String name, String country, String location, String description) {
        Destination d = new Destination();
        d.setName(name);
        d.setCountry(country);
        d.setLocation(location);
        d.setDescription(description);
        return destinations.save(d);
    }

    private void tour(Destination destination, String name, String duration, String description,
                      String price, int slots) {
        TourPackage p = new TourPackage();
        p.setDestination(destination);
        p.setPackageName(name);
        p.setDuration(duration);
        p.setDescription(description);
        p.setPrice(new BigDecimal(price));
        p.setAvailableSlots(slots);
        packages.save(p);
    }
}
