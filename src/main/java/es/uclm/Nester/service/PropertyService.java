package es.uclm.Nester.service;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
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
        public List<Property> buscarAlojamiento(String destino, Property.PropertyType type) {
        String searchDestino = (destino != null && !destino.trim().isEmpty()) ? destino.trim() : null;
        return propertyRepository.buscarAlojamiento(searchDestino, type);
    }
}
