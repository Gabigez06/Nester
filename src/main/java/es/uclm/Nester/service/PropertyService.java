package es.uclm.Nester.service;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.EnumSet;
import java.util.Set;

import org.springframework.stereotype.Service;

import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.repository.PropertyRepository;

@Service
public class PropertyService {

    private final PropertyRepository propertyRepository;

    public PropertyService(PropertyRepository propertyRepository) {
        this.propertyRepository = propertyRepository;
    }

    public Property publish(Property property) {
        if (property == null) {
            throw new IllegalArgumentException("El inmueble es obligatorio.");
        }

        if (property.getOwner() == null
                || property.getOwner().getRole() != UserRole.PROPIETARIO) {
            throw new IllegalArgumentException(
                    "Solo un propietario puede publicar inmuebles.");
        }

        if (property.getRooms().size() > property.getBedrooms()) {
            throw new IllegalArgumentException(
                    "No puedes ofertar más habitaciones que las que tiene el inmueble.");
        }

        long roomCapacity = 0;
        Set<String> roomNames = new HashSet<>();
        for (var room : property.getRooms()) {
            roomCapacity += room.getGuestCapacity();
            if (!roomNames.add(room.getName().toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException(
                        "Los nombres de las habitaciones no pueden repetirse.");
            }
        }

        if (roomCapacity > property.getGuestCapacity()) {
            throw new IllegalArgumentException(
                    "La capacidad ofertada por habitaciones no puede superar la capacidad total del inmueble.");
        }

        return propertyRepository.save(property);
    }

    public List<Property> obtenerTodos() {
        return propertyRepository.findAll();
    }
    public List<Property> buscarAlojamiento(
            String destino,
            Property.PropertyType type) {
        return buscarAlojamiento(destino, type, null, null, Set.of());
    }

    public List<Property> buscarAlojamiento(
            String destino,
            Property.PropertyType type,
            Property.BookingMode bookingMode,
            Property.PoliticaCancelacion politicaCancelacion,
            Set<Property.Complement> complements) {
        String searchDestino = destino == null || destino.isBlank()
                ? null
                : destino.trim();

        Set<Property.BookingMode> bookingModes = bookingModesFor(bookingMode);
        Set<Property.Complement> selectedComplements =
                complements == null || complements.isEmpty()
                        ? EnumSet.allOf(Property.Complement.class)
                        : Set.copyOf(complements);
        long complementCount = complements == null ? 0 : complements.size();

        return propertyRepository.buscarAlojamiento(
                searchDestino,
                type,
                bookingModes,
                politicaCancelacion,
                selectedComplements,
                complementCount);
    }

    private Set<Property.BookingMode> bookingModesFor(
            Property.BookingMode bookingMode) {
        if (bookingMode == null) {
            return EnumSet.allOf(Property.BookingMode.class);
        }
        if (bookingMode == Property.BookingMode.DIRECT) {
            return EnumSet.of(
                    Property.BookingMode.DIRECT,
                    Property.BookingMode.BOTH);
        }
        if (bookingMode == Property.BookingMode.REQUEST) {
            return EnumSet.of(
                    Property.BookingMode.REQUEST,
                    Property.BookingMode.BOTH);
        }
        return Set.of(Property.BookingMode.BOTH);
    }
}