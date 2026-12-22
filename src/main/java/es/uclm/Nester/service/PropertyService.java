package es.uclm.nester.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.PropertyRoom;
import es.uclm.nester.domain.PropertySearchStay;
import es.uclm.nester.domain.RentalRequest;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.repository.PaymentRepository;
import es.uclm.nester.repository.PropertyRepository;
import es.uclm.nester.repository.PropertySearchRepository.Criteria;
import es.uclm.nester.repository.RentalRequestRepository;
import es.uclm.nester.repository.UserNotificationRepository;
import es.uclm.nester.repository.WishlistRepository;

@Service
public class PropertyService {

    private static final List<RentalRequest.Status> STATUSES_BLOCKING_DATES = List.of(
            RentalRequest.Status.PENDIENTE_PAGO,
            RentalRequest.Status.CONFIRMADA);

    private final PropertyRepository propertyRepository;
    private final RentalRequestRepository rentalRequestRepository;
    private final PaymentRepository paymentRepository;
    private final UserNotificationRepository userNotificationRepository;
    private final WishlistRepository wishlistRepository;

    PropertyService(PropertyRepository propertyRepository) {
        this(propertyRepository, null, null, null, null);
    }

    @Autowired
    public PropertyService(
            PropertyRepository propertyRepository,
            RentalRequestRepository rentalRequestRepository,
            PaymentRepository paymentRepository,
            UserNotificationRepository userNotificationRepository,
            WishlistRepository wishlistRepository) {
        this.propertyRepository = propertyRepository;
        this.rentalRequestRepository = rentalRequestRepository;
        this.paymentRepository = paymentRepository;
        this.userNotificationRepository = userNotificationRepository;
        this.wishlistRepository = wishlistRepository;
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
        if (!property.getPostalCode().matches("\\d+")) {
            throw new IllegalArgumentException("El código postal solo puede contener números.");
        }
        requireText(property.getAddress(), "La dirección");
        requireText(property.getDescription(), "La descripción");
        requirePositive(property.getBedrooms(), "El número de habitaciones");
        requirePositive(property.getBeds(), "El número de camas");
        requirePositive(property.getBathrooms(), "El número de baños");
        requirePositive(property.getGuestCapacity(), "La capacidad de huéspedes");
        validateOffer(property, newPublication);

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

    private static void validateOffer(Property property, boolean newPublication) {
        boolean roomType = property.getType() == Property.PropertyType.HABITACION;
        if (property.isRoomOnly() || (newPublication && roomType)) {
            if (property.getPricePerNight() != null) {
                throw new IllegalArgumentException("Indica el precio por noche de cada habitación.");
            }
            if (property.getRooms().isEmpty()) {
                throw new IllegalArgumentException("Debes ofertar al menos una habitación.");
            }
            return;
        }

        if (property.getPricePerNight() == null || property.getPricePerNight().signum() <= 0) {
            throw new IllegalArgumentException("El precio por noche debe ser mayor que cero.");
        }
        if (newPublication && !property.getRooms().isEmpty()) {
            throw new IllegalArgumentException("Selecciona Habitación para ofertar habitaciones por separado.");
        }
    }

    @Transactional(readOnly = true)
    public Property getPropertyForOwner(Long propertyId, User owner) {
        return findPropertyForOwner(propertyId, owner);
    }

    @Transactional
    public Property updateProperty(Long propertyId, User owner, Property updatedProperty) {
        return persistPropertyUpdate(propertyId, owner, updatedProperty, List.of(), List.of());
    }

    @Transactional
    public List<String> deleteProperty(Long propertyId, User owner) {
        Property property = findPropertyForOwner(propertyId, owner);
        List<RentalRequest> rentalRequests = rentalRequestRepository.findByProperty_Id(propertyId);
        boolean hasNonCancelledRequest = rentalRequests.stream()
                .anyMatch(request -> request.getStatus() != RentalRequest.Status.CANCELADA);
        if (hasNonCancelledRequest) {
            throw new IllegalArgumentException(
                    "No se puede borrar un inmueble con solicitudes que no estén canceladas.");
        }

        List<String> imagePaths = List.copyOf(property.getImagePaths());
        userNotificationRepository.deleteByPropertyId(propertyId);
        paymentRepository.deleteByPropertyId(propertyId);
        rentalRequestRepository.deleteAll(rentalRequests);
        wishlistRepository.findByProperties_Id(propertyId)
                .forEach(wishlist -> wishlist.removeProperty(property));
        propertyRepository.delete(property);
        return imagePaths;
    }

    @Transactional
    public Property updateProperty(
            Long propertyId,
            User owner,
            Property updatedProperty,
            List<String> imagePathsToRemove,
            List<String> addedImagePaths) {
        return persistPropertyUpdate(propertyId, owner, updatedProperty, imagePathsToRemove, addedImagePaths);
    }

    private Property persistPropertyUpdate(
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

        if (existingProperty.getType() == updatedProperty.getType()
                && updatedProperty.getType() != Property.PropertyType.HABITACION
                && updatedProperty.getRooms().isEmpty()) {
            for (PropertyRoom room : existingProperty.getRooms()) {
                updatedProperty.addRoom(room.getName(), room.getGuestCapacity(), room.getPricePerNight());
            }
        }
        validateProperty(updatedProperty, false);
        List<Long> removedRoomIds = existingProperty.getRooms().stream()
                .filter(room -> updatedProperty.getRooms().stream().noneMatch(room::hasSameName))
                .map(PropertyRoom::getId)
                .filter(Objects::nonNull)
                .toList();
        if (!removedRoomIds.isEmpty() && propertyRepository.hasRequestsForRooms(removedRoomIds)) {
            throw new IllegalArgumentException("No puedes retirar una habitación con solicitudes o reservas asociadas.");
        }

        existingProperty.replaceEditableDetails(updatedProperty);
        requestedRemovals.forEach(existingProperty::removeImagePath);
        newImagePaths.forEach(existingProperty::addImagePath);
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
        return buscarAlojamiento(
                destino,
                type,
                bookingMode,
                politicaCancelacion,
                complements,
                PropertySearchStay.ANY);
    }

    public List<Property> buscarAlojamiento(
            String destino,
            Property.PropertyType type,
            Property.BookingMode bookingMode,
            Property.PoliticaCancelacion politicaCancelacion,
            Set<Property.Complement> complements,
            PropertySearchStay stay) {

        validateDateRange(stay.checkIn(), stay.checkOut());
        validatePriceRange(stay.minPrice(), stay.maxPrice());
        validateGuests(stay.guests());

        String searchDestino = destino == null || destino.isBlank()
                ? null
                : escapeLikeWildcards(destino.trim());

        Set<Property.BookingMode> bookingModes = bookingModesFor(bookingMode);
        Set<Property.Complement> selectedComplements =
                complements == null || complements.isEmpty()
                        ? EnumSet.allOf(Property.Complement.class)
                        : Set.copyOf(complements);
        long complementCount = complements == null ? 0 : complements.size();

        PropertySearchStay effectiveStay = stay.checkIn() == null || stay.checkOut() == null
                ? new PropertySearchStay(null, null, stay.minPrice(), stay.maxPrice(), stay.guests())
                : stay;

        return propertyRepository.buscarAlojamiento(
                new Criteria(searchDestino, type, bookingModes, politicaCancelacion,
                        selectedComplements, complementCount, effectiveStay),
                STATUSES_BLOCKING_DATES);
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
