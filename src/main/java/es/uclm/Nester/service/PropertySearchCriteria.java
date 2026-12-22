package es.uclm.nester.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import es.uclm.nester.domain.Property;

public final class PropertySearchCriteria {

    private String destination;
    private Property.PropertyType type;
    private Property.BookingMode bookingMode;
    private Property.PoliticaCancelacion cancellationPolicy;
    private Set<Property.Complement> complements;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Integer guests;

    private PropertySearchCriteria() {
    }

    public static PropertySearchCriteria create() {
        return new PropertySearchCriteria();
    }

    public PropertySearchCriteria destination(String value) { destination = value; return this; }
    public PropertySearchCriteria type(Property.PropertyType value) { type = value; return this; }
    public PropertySearchCriteria bookingMode(Property.BookingMode value) { bookingMode = value; return this; }
    public PropertySearchCriteria cancellationPolicy(Property.PoliticaCancelacion value) { cancellationPolicy = value; return this; }
    public PropertySearchCriteria complements(Set<Property.Complement> value) { complements = value; return this; }
    public PropertySearchCriteria checkIn(LocalDate value) { checkIn = value; return this; }
    public PropertySearchCriteria checkOut(LocalDate value) { checkOut = value; return this; }
    public PropertySearchCriteria minPrice(BigDecimal value) { minPrice = value; return this; }
    public PropertySearchCriteria maxPrice(BigDecimal value) { maxPrice = value; return this; }
    public PropertySearchCriteria guests(Integer value) { guests = value; return this; }

    public String destination() { return destination; }
    public Property.PropertyType type() { return type; }
    public Property.BookingMode bookingMode() { return bookingMode; }
    public Property.PoliticaCancelacion cancellationPolicy() { return cancellationPolicy; }
    public Set<Property.Complement> complements() { return complements; }
    public LocalDate checkIn() { return checkIn; }
    public LocalDate checkOut() { return checkOut; }
    public BigDecimal minPrice() { return minPrice; }
    public BigDecimal maxPrice() { return maxPrice; }
    public Integer guests() { return guests; }
}
