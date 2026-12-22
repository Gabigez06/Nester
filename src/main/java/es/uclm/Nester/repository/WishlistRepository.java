package es.uclm.nester.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import es.uclm.nester.domain.Wishlist;

public interface WishlistRepository extends JpaRepository<Wishlist, Long> {

    Optional<Wishlist> findByUserId(Long userId);

    List<Wishlist> findByProperties_Id(Long propertyId);
}
