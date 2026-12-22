package es.uclm.nester.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PropertySearchStay(
        LocalDate checkIn,
        LocalDate checkOut,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Integer guests) {

    public static final PropertySearchStay ANY = new PropertySearchStay(null, null, null, null, null);
}
