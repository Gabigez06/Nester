package es.uclm.Nester.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.OrderColumn;

@Entity
@Table(name = "properties")
public class Property {
    public static final int MAX_IMAGES = 5;

    public enum PropertyType {
        PISO,
        CASA,
        HABITACION
    }

    public enum Complement {
        WIFI,
        LAVADORA,
        AIRE_ACONDICIONADO,
        CALEFACCION,
        COCINA,
        TELEVISION,
        PARKING,
        PISCINA,
        JACUZZI,
        ASCENSOR,
        BALCON;

        public String getDisplayName() {
            return switch (this) {
                case WIFI -> "Wifi";
                case LAVADORA -> "Lavadora";
                case AIRE_ACONDICIONADO -> "Aire acondicionado";
                case CALEFACCION -> "Calefacción";
                case COCINA -> "Cocina";
                case TELEVISION -> "Televisión";
                case PARKING -> "Parking";
                case PISCINA -> "Piscina";
                case JACUZZI -> "Jacuzzi";
                case ASCENSOR -> "Ascensor";
                case BALCON -> "Balcón";
            };
        }
    }

    public enum BookingMode {
        DIRECT,
        REQUEST,
        BOTH
    }

    public enum PoliticaCancelacion {
        NO_REEMBOLSABLE("No reembolsable", 0),
        REEMBOLSABLE("Reembolsable al 100 %", 100),
        REEMBOLSABLE_50_PER("Reembolsable al 50 %", 50),
        REEMBOLSABLE_90_PER("Reembolsable al 90 %", 90);

        private final String displayName;
        private final int refundPercentage;

        PoliticaCancelacion(String displayName, int refundPercentage) {
            this.displayName = displayName;
            this.refundPercentage = refundPercentage;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getRefundPercentage() {
            return refundPercentage;
        }

        public static List<PoliticaCancelacion> forNewPublications() {
            return List.of(NO_REEMBOLSABLE, REEMBOLSABLE, REEMBOLSABLE_50_PER);
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String country;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String postalCode;

    @Column(nullable = false)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PropertyType type;

    @Column(nullable = false)
    private int bedrooms;

    @Column(nullable = false)
    private int beds;

    @Column(nullable = false)
    private int bathrooms;

    @Column(nullable = false)
    private int guestCapacity;

    @ElementCollection
    @CollectionTable(
            name = "property_complements",
            joinColumns = @JoinColumn(name = "property_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "complement")
    private Set<Complement> complements = new LinkedHashSet<>();

    @ElementCollection
    @CollectionTable(
            name = "property_images",
            joinColumns = @JoinColumn(name = "property_id")
    )
    @OrderColumn(name = "image_order")
    @Column(name = "image_path", nullable = false, length = 512)
    private List<String> imagePaths = new ArrayList<>();

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(precision = 10, scale = 2)
    private BigDecimal pricePerNight;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_mode", nullable = false)
    private BookingMode bookingMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "politica_cancelacion", nullable = false)
    private PoliticaCancelacion politicaCancelacion;

    @ManyToOne
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @OneToMany(mappedBy = "property", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PropertyRoom> rooms = new ArrayList<>();

    protected Property() {
    }

    public Property(
            String title,
            String country,
            String city,
            String postalCode,
            String address,
            PropertyType type,
            int bedrooms,
            int beds,
            int bathrooms,
            int guestCapacity,
            Set<Complement> complements,
            String description,
            BigDecimal pricePerNight,
            User owner,
            BookingMode bookingMode,
            PoliticaCancelacion politicaCancelacion) {
        this.title = title;
        this.country = country;
        this.city = city;
        this.postalCode = postalCode;
        this.address = address;
        this.type = type;
        this.bedrooms = bedrooms;
        this.beds = beds;
        this.bathrooms = bathrooms;
        this.guestCapacity = guestCapacity;
        this.complements = complements == null
                ? new LinkedHashSet<>()
                : new LinkedHashSet<>(complements);
        this.description = description;
        this.pricePerNight = pricePerNight;
        this.owner = owner;
        this.bookingMode = Objects.requireNonNull(
                bookingMode,
                "El modo de reserva es obligatorio.");
        this.politicaCancelacion = Objects.requireNonNull(
                politicaCancelacion,
                "La política de cancelación es obligatoria.");
    }

    public Property(
            String title,
            String country,
            String city,
            String postalCode,
            String address,
            PropertyType type,
            int bedrooms,
            int beds,
            int bathrooms,
            int guestCapacity,
            Set<Complement> complements,
            String description,
            BigDecimal pricePerNight,
            User owner,
            BookingMode bookingMode) {
        this(
                title,
                country,
                city,
                postalCode,
                address,
                type,
                bedrooms,
                beds,
                bathrooms,
                guestCapacity,
                complements,
                description,
                pricePerNight,
                owner,
                bookingMode,
                PoliticaCancelacion.REEMBOLSABLE);
    }

    /**
     * Constructor compatible con el booleano anterior:
     * true permite solicitud y reserva directa; false solo solicitud.
     */
    public Property(
            String title,
            String country,
            String city,
            String postalCode,
            String address,
            PropertyType type,
            int bedrooms,
            int beds,
            int bathrooms,
            int guestCapacity,
            Set<Complement> complements,
            String description,
            BigDecimal pricePerNight,
            boolean immediateReservationAllowed,
            User owner) {
        this(
                title,
                country,
                city,
                postalCode,
                address,
                type,
                bedrooms,
                beds,
                bathrooms,
                guestCapacity,
                complements,
                description,
                pricePerNight,
                owner,
                immediateReservationAllowed ? BookingMode.BOTH : BookingMode.REQUEST);
    }

    public void trimTextFields() {
        title = trimIfPresent(title);
        country = trimIfPresent(country);
        city = trimIfPresent(city);
        postalCode = trimIfPresent(postalCode);
        address = trimIfPresent(address);
        description = trimIfPresent(description);
    }

    public void replaceEditableDetails(Property updatedProperty) {
        title = updatedProperty.title;
        country = updatedProperty.country;
        city = updatedProperty.city;
        postalCode = updatedProperty.postalCode;
        address = updatedProperty.address;
        type = updatedProperty.type;
        bedrooms = updatedProperty.bedrooms;
        beds = updatedProperty.beds;
        bathrooms = updatedProperty.bathrooms;
        guestCapacity = updatedProperty.guestCapacity;
        complements.clear();
        complements.addAll(updatedProperty.complements);
        description = updatedProperty.description;
        pricePerNight = updatedProperty.pricePerNight;
        bookingMode = updatedProperty.bookingMode;
        politicaCancelacion = updatedProperty.politicaCancelacion;

        rooms.removeIf(room -> updatedProperty.rooms.stream().noneMatch(room::hasSameName));
        for (PropertyRoom updatedRoom : updatedProperty.rooms) {
            rooms.stream().filter(updatedRoom::hasSameName).findFirst().ifPresentOrElse(
                    room -> room.updateDetails(updatedRoom),
                    () -> addRoom(updatedRoom.getName(), updatedRoom.getGuestCapacity(),
                            updatedRoom.getPricePerNight()));
        }
    }

    private static String trimIfPresent(String value) {
        return value == null ? null : value.trim();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCountry() {
        return country;
    }

    public String getCity() {
        return city;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public String getAddress() {
        return address;
    }

    public PropertyType getType() {
        return type;
    }

    public int getBedrooms() {
        return bedrooms;
    }

    public int getBeds() {
        return beds;
    }

    public int getBathrooms() {
        return bathrooms;
    }

    public int getGuestCapacity() {
        return guestCapacity;
    }

    public Set<Complement> getComplements() {
        return Collections.unmodifiableSet(complements);
    }

    public List<String> getImagePaths() {
        return Collections.unmodifiableList(imagePaths);
    }

    public void addImagePath(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            throw new IllegalArgumentException("La ruta de la imagen es obligatoria.");
        }
        if (imagePaths.size() >= MAX_IMAGES) {
            throw new IllegalArgumentException(
                    "Un inmueble puede tener como máximo 5 imágenes.");
        }

        imagePaths.add(imagePath.trim());
    }

    public boolean removeImagePath(String imagePath) {
        return imagePaths.remove(imagePath);
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPricePerNight() {
        return pricePerNight;
    }

    public boolean isRoomOnly() {
        return type == PropertyType.HABITACION && pricePerNight == null;
    }

    public BigDecimal getDisplayPricePerNight() {
        if (!isRoomOnly()) {
            return pricePerNight;
        }
        return rooms.stream()
                .map(PropertyRoom::getPricePerNight)
                .min(BigDecimal::compareTo)
                .orElse(null);
    }

    public BookingMode getBookingMode() {
        return bookingMode;
    }

    public PoliticaCancelacion getPoliticaCancelacion() {
        return politicaCancelacion;
    }

    public User getOwner() {
        return owner;
    }

    public List<PropertyRoom> getRooms() {
        return Collections.unmodifiableList(rooms);
    }

    public void addRoom(
            String name,
            int roomGuestCapacity,
            BigDecimal roomPricePerNight) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la habitación es obligatorio.");
        }
        if (roomGuestCapacity < 1) {
            throw new IllegalArgumentException(
                    "La capacidad de cada habitación debe ser al menos 1.");
        }
        if (roomPricePerNight == null || roomPricePerNight.signum() <= 0) {
            throw new IllegalArgumentException(
                    "El precio de cada habitación debe ser positivo.");
        }

        rooms.add(new PropertyRoom(
                this,
                name.trim(),
                roomGuestCapacity,
                roomPricePerNight));
    }

    public boolean removeRoom(PropertyRoom room) {
        return rooms.remove(room);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Property other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
  
    public boolean isImmediateReservationAllowed() {
        return bookingMode == BookingMode.DIRECT
                || bookingMode == BookingMode.BOTH;
    }
}
