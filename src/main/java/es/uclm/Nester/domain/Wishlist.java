package es.uclm.nester.domain;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Collections;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "wishlists")
public class Wishlist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToMany
    @JoinTable(
            name = "wishlist_properties",
            joinColumns = @JoinColumn(name = "wishlist_id"),
            inverseJoinColumns = @JoinColumn(name = "property_id"))
    private Set<Property> properties = new LinkedHashSet<>();

    protected Wishlist() {
    }

    public Wishlist(User user) {
        this.user = user;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Set<Property> getProperties() {
        return Collections.unmodifiableSet(properties);
    }

    public void addProperty(Property property) {
        if (property == null) {
            throw new IllegalArgumentException("El inmueble es obligatorio.");
        }
        this.properties.add(property);
    }

    public void removeProperty(Property property) {
        if (property == null) {
            throw new IllegalArgumentException("El inmueble es obligatorio.");
        }
        this.properties.remove(property);
    }
}
