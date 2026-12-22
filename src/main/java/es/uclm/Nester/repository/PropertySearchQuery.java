package es.uclm.nester.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Set;

import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.RentalRequest;

public record PropertySearchQuery(
        Destination destination,
        Features features,
        PriceAndGuests priceAndGuests,
        Availability availability) {

    public record Destination(
            String text,
            Property.PropertyType type,
            Set<Property.BookingMode> bookingModes) {
    }

    public record Features(
            Property.PoliticaCancelacion cancellationPolicy,
            Set<Property.Complement> complements,
            long complementCount) {
    }

    public record PriceAndGuests(
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Integer guests) {
    }

    public record Availability(
            LocalDate checkIn,
            LocalDate checkOut,
            Collection<RentalRequest.Status> blockingStatuses) {
    }
}
