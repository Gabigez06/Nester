package es.uclm.nester.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.repository.PropertyRepository;
import es.uclm.nester.repository.PropertySearchQuery;

@Service
public class PropertyService {

    private static final List<RentalRequest.Status> STATUSES_BLOCKING_DATES = List.of(
            RentalRequest.Status.PENDIENTE_PAGO,
            RentalRequest.Status.CONFIRMADA);

    private final PropertyRepository propertyRepository;

    public PropertyService(PropertyRepository propertyRepository) {
        this.propertyRepository = propertyRepository;
    }

    public Property publish(Property property) {
        if (property == null) {
            throw new IllegalArgumentException("El inmueble es obligatorio.");
        }

        validateProperty(property, true);
        return propertyRepository.save(property);
    }

    private static void validateProperty(Property property, boolean newPublication) {
        property.trimTextFields();

        requireText(property.getTitle(), "El título");
        requireText(property.getCountry(), "El país");
        requireText(property.getCity(), "La ciudad");
        requireText(property.getPostalCode(), "El código postal");
        requireText(property.getAddress(), "La dirección");
        requireText(property.getDescription(), "La descripción");
        requirePositive(property.getBedrooms(), "El número de habitaciones");
        requirePositive(property.getBeds(), "El número de camas");
        requirePositive(property.getBathrooms(), "El número de baños");
        requirePositive(property.getGuestCapacity(), "La capacidad de huéspedes");
        if (property.getPricePerNight() == null || property.getPricePerNight().signum() <= 0) {
            throw new IllegalArgumentException("El precio por noche debe ser mayor que cero.");
        }

        if (property.getOwner() == null
                || property.getOwner().getRole() != UserRole.PROPIETARIO) {
            throw new IllegalArgumentException(
                    "Solo un propietario puede publicar inmuebles.");
        }

        if (newPublication && !Property.PoliticaCancelacion.forNewPublications()
                .contains(property.getPoliticaCancelacion())) {
            throw new IllegalArgumentException(
                    "Selecciona una política de cancelación para nuevas publicaciones.");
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
    }

    @Transactional(readOnly = true)
    public Property getPropertyForOwner(Long propertyId, User owner) {
        return findPropertyForOwner(propertyId, owner);
    }

    @Transactional
    public Property updateProperty(Long propertyId, User owner, Property updatedProperty) {
        return updatePropertyInternal(propertyId, owner, updatedProperty, List.of(), List.of());
    }

    @Transactional
    public Property updateProperty(
            Long propertyId,
            User owner,
            Property updatedProperty,
            List<String> imagePathsToRemove,
            List<String> addedImagePaths) {
        return updatePropertyInternal(
                propertyId, owner, updatedProperty, imagePathsToRemove, addedImagePaths);
    }

    private Property updatePropertyInternal(
            Long propertyId,
            User owner,
            Property updatedProperty,
            List<String> imagePathsToRemove,
            List<String> addedImagePaths) {
        if (updatedProperty == null) {
            throw new IllegalArgumentException("El inmueble es obligatorio.");
        }
        if (owner == null || updatedProperty.getOwner() == null
                || !Objects.equals(updatedProperty.getOwner().getId(), owner.getId())) {
            throw new IllegalArgumentException("Solo el propietario puede modificar el inmueble.");
        }

        Property existingProperty = findPropertyForOwner(propertyId, owner);
        List<String> requestedRemovals = imagePathsToRemove == null
                ? List.of()
                : imagePathsToRemove;
        List<String> newImagePaths = addedImagePaths == null
                ? List.of()
                : addedImagePaths;
        if (requestedRemovals.stream().distinct().count() != requestedRemovals.size()
                || !existingProperty.getImagePaths().containsAll(requestedRemovals)) {
            throw new IllegalArgumentException(
                    "Solo puedes eliminar imágenes de esta propiedad.");
        }
        int resultingImageCount = existingProperty.getImagePaths().size()
                - requestedRemovals.size() + newImagePaths.size();
        if (resultingImageCount > Property.MAX_IMAGES) {
            throw new IllegalArgumentException(
                    "Una propiedad puede tener como máximo 5 imágenes.");
        }

        existingProperty.replaceEditableDetails(updatedProperty);
        requestedRemovals.forEach(existingProperty::removeImagePath);
        newImagePaths.forEach(existingProperty::addImagePath);
        validateProperty(existingProperty, false);
        return propertyRepository.save(existingProperty);
    }

    private Property findPropertyForOwner(Long propertyId, User owner) {
        if (owner == null || owner.getRole() != UserRole.PROPIETARIO || owner.getId() == null) {
            throw new IllegalArgumentException(
                    "Solo un propietario puede consultar o modificar sus inmuebles.");
        }

        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se ha encontrado el inmueble solicitado."));
        if (property.getOwner() == null
                || !Objects.equals(property.getOwner().getId(), owner.getId())) {
            throw new IllegalArgumentException(
                    "No tienes permiso para modificar este inmueble.");
        }
        return property;
    }

    private static void requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " es obligatorio.");
        }
    }

    private static void requirePositive(int value, String fieldName) {
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " debe ser mayor que cero.");
        }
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
        return buscarAlojamiento(PropertySearchCriteria.create()
                .destination(destino)
                .type(type)
                .bookingMode(bookingMode)
                .cancellationPolicy(politicaCancelacion)
                .complements(complements));
    }

    public List<Property> buscarAlojamiento(PropertySearchCriteria criteria) {
        LocalDate checkIn = criteria.checkIn();
        LocalDate checkOut = criteria.checkOut();
        BigDecimal minPrice = criteria.minPrice();
        BigDecimal maxPrice = criteria.maxPrice();
        Integer guests = criteria.guests();
        validateDateRange(checkIn, checkOut);
        validatePriceRange(minPrice, maxPrice);
        validateGuests(guests);

        String destino = criteria.destination();
        String searchDestino = destino == null || destino.isBlank()
                ? null
                : escapeLikeWildcards(destino.trim());

        Set<Property.BookingMode> bookingModes = bookingModesFor(criteria.bookingMode());
        Set<Property.Complement> complements = criteria.complements();
        Set<Property.Complement> selectedComplements =
                complements == null || complements.isEmpty()
                        ? EnumSet.allOf(Property.Complement.class)
                        : Set.copyOf(complements);
        long complementCount = complements == null ? 0 : complements.size();

        LocalDate effectiveCheckIn = checkIn;
        LocalDate effectiveCheckOut = checkOut;
        if (effectiveCheckIn == null || effectiveCheckOut == null) {
            effectiveCheckIn = null;
            effectiveCheckOut = null;
        }

        return propertyRepository.buscarAlojamiento(new PropertySearchQuery(
                new PropertySearchQuery.Destination(
                        searchDestino, criteria.type(), bookingModes),
                new PropertySearchQuery.Features(
                        criteria.cancellationPolicy(), selectedComplements, complementCount),
                new PropertySearchQuery.PriceAndGuests(minPrice, maxPrice, guests),
                new PropertySearchQuery.Availability(
                        effectiveCheckIn, effectiveCheckOut, STATUSES_BLOCKING_DATES)));
    }

    private static void validateDateRange(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn != null && checkOut != null && !checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException(
                    "La fecha de salida debe ser posterior a la fecha de entrada.");
        }
    }

    private static void validatePriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && minPrice.signum() < 0) {
            throw new IllegalArgumentException("El precio mínimo no puede ser negativo.");
        }
        if (maxPrice != null && maxPrice.signum() < 0) {
            throw new IllegalArgumentException("El precio máximo no puede ser negativo.");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException(
                    "El precio mínimo no puede ser mayor que el máximo.");
        }
    }

    private static void validateGuests(Integer guests) {
        if (guests != null && guests < 1) {
            throw new IllegalArgumentException(
                    "El número de huéspedes debe ser al menos 1.");
        }
    }

    private static String escapeLikeWildcards(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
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

    public List<Property> getPropertiesForOwner(User owner) {
        if (owner == null || owner.getRole() != UserRole.PROPIETARIO) {
            throw new IllegalArgumentException(
                    "Solo un propietario puede consultar sus inmuebles.");
        }

        return propertyRepository.findByOwnerId(owner.getId());
    }
}
