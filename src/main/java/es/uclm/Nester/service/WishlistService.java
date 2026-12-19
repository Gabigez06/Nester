package es.uclm.Nester.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.Wishlist;
import es.uclm.Nester.repository.WishlistRepository;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;

    public WishlistService(WishlistRepository wishlistRepository) {
        this.wishlistRepository = wishlistRepository;
    }

    @Transactional
    public Wishlist getOrCreateForUser(User user) {
        if (user == null) {
            throw new IllegalArgumentException("El usuario es obligatorio.");
        }

        return wishlistRepository.findByUserId(user.getId())
                .orElseGet(() -> wishlistRepository.save(new Wishlist(user)));
    }
}