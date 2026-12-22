package es.uclm.nester.service;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.Collections;
import java.util.LinkedHashSet;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.domain.Wishlist;
import es.uclm.nester.repository.PropertyRepository;
import es.uclm.nester.repository.WishlistRepository;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final PropertyRepository propertyRepository;

    public WishlistService(
            WishlistRepository wishlistRepository,
            PropertyRepository propertyRepository) {
        this.wishlistRepository = wishlistRepository;
        this.propertyRepository = propertyRepository;
    }

    @Transactional
    public Wishlist getOrCreateForUser(User user) {
        return findOrCreateWishlist(user);
    }

    @Transactional
    public Set<Property> getPropertiesForUser(User user) {
        Wishlist wishlist = findOrCreateWishlist(user);

        return Collections.unmodifiableSet(
                new LinkedHashSet<>(wishlist.getProperties()));
    }

    @Transactional
    public Wishlist addProperty(User user, Long propertyId) {
        requireInquilino(user);
        if (propertyId == null) {
            throw new IllegalArgumentException("El inmueble es obligatorio.");
        }

        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado el inmueble."));

        Wishlist wishlist = findOrCreateWishlist(user);
        wishlist.addProperty(property);
        return wishlistRepository.save(wishlist);
    }

    @Transactional
    public Wishlist removeProperty(User user, Long propertyId) {
        requireInquilino(user);
        if (propertyId == null) {
            throw new IllegalArgumentException("El inmueble es obligatorio.");
        }

        Wishlist wishlist = wishlistRepository.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El usuario no tiene lista de deseos."));

        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado el inmueble."));

        wishlist.removeProperty(property);
        return wishlistRepository.save(wishlist);
    }

    @Transactional(readOnly = true)
    public Set<Long> getWishedPropertyIds(User user) {
        if (user == null || user.getRole() != UserRole.INQUILINO) {
            return Set.of();
        }

        return wishlistRepository.findByUserId(user.getId())
                .map(wishlist -> wishlist.getProperties().stream()
                        .map(Property::getId)
                        .collect(Collectors.toSet()))
                .orElseGet(Set::of);
    }

    private Wishlist findOrCreateWishlist(User user) {
        requireInquilino(user);

        return wishlistRepository.findByUserId(user.getId())
                .orElseGet(() -> wishlistRepository.save(new Wishlist(user)));
    }

    private void requireInquilino(User user) {
        if (user == null) {
            throw new IllegalArgumentException("El usuario es obligatorio.");
        }
        if (user.getRole() != UserRole.INQUILINO) {
            throw new IllegalArgumentException(
                    "Solo un inquilino puede tener lista de deseos.");
        }
    }
}
