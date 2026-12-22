package es.uclm.Nester.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import es.uclm.Nester.domain.Wishlist;

public interface WishlistRepository extends JpaRepository<Wishlist, Long> {

    Optional<Wishlist> findByUserId(Long userId);

    List<Wishlist> findByProperties_Id(Long propertyId);
}
