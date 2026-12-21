package es.uclm.Nester.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import es.uclm.Nester.domain.Property;

public interface PropertyRepository extends JpaRepository<Property, Long> {
    
    @Query("SELECT p FROM Property p WHERE " +
           "(:destino IS NULL OR LOWER(p.city) LIKE LOWER(CONCAT('%', :destino, '%')) OR " +
           "LOWER(p.country) LIKE LOWER(CONCAT('%', :destino, '%')) OR " +
           "LOWER(p.title) LIKE LOWER(CONCAT('%', :destino, '%'))) AND " +
           "(:type IS NULL OR p.type = :type)")
    List<Property> buscarAlojamiento(@Param("destino") String destino, @Param("type") Property.PropertyType type);
}
