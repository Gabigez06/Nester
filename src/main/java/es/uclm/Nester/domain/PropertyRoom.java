package es.uclm.Nester.domain;

import java.math.BigDecimal;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "property_rooms")
public class PropertyRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "property_id", nullable = false)
    private Property property;

    @Column(nullable = false)
    private String name;

    @Column(name = "guest_capacity", nullable = false)
    private int guestCapacity;

    @Column(name = "price_per_night", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerNight;

    protected PropertyRoom() {
    }

    PropertyRoom(
            Property property,
            String name,
            int guestCapacity,
            BigDecimal pricePerNight) {
        this.property = property;
        this.name = name;
        this.guestCapacity = guestCapacity;
        this.pricePerNight = pricePerNight;
    }

    public Long getId() {
        return id;
    }

    public Property getProperty() {
        return property;
    }

    public String getName() {
        return name;
    }

    public int getGuestCapacity() {
        return guestCapacity;
    }

    public BigDecimal getPricePerNight() {
        return pricePerNight;
    }

    public boolean hasSameName(PropertyRoom other) {
        return name.toLowerCase(Locale.ROOT).equals(other.name.toLowerCase(Locale.ROOT));
    }

    void updateDetails(PropertyRoom updatedRoom) {
        name = updatedRoom.name;
        guestCapacity = updatedRoom.guestCapacity;
        pricePerNight = updatedRoom.pricePerNight;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof PropertyRoom other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
