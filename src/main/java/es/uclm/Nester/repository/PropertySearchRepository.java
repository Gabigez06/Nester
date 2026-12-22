package es.uclm.nester.repository;

import java.util.Collection;
import java.util.List;
import java.util.Set;

import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.PropertySearchStay;
import es.uclm.nester.domain.RentalRequest;

public interface PropertySearchRepository {

    record Criteria(
            String destino,
            Property.PropertyType type,
            Set<Property.BookingMode> bookingModes,
            Property.PoliticaCancelacion politicaCancelacion,
            Set<Property.Complement> complements,
            long complementCount,
            PropertySearchStay stay) {
    }

    List<Property> buscarAlojamiento(Criteria criteria, Collection<RentalRequest.Status> blockingStatuses);
}
