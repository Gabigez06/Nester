package es.uclm.nester.web;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.service.AuthenticatedUserService;
import es.uclm.nester.service.PropertyImageStorageService;
import es.uclm.nester.service.PropertyService;
import jakarta.servlet.http.HttpSession;

@Controller
public class PropertyController {

    private static final String LOGIN_REDIRECT = "redirect:/login";
    private static final String HOME_REDIRECT = "redirect:/";
    private static final String OWNER_PROPERTIES_REDIRECT = "redirect:/propietario/propiedades";
    private static final String ERROR_ATTRIBUTE = "error";

    private final PropertyService propertyService;
    private final AuthenticatedUserService authenticatedUserService;
    private final PropertyImageStorageService propertyImageStorageService;

    public PropertyController(
            PropertyService propertyService,
            AuthenticatedUserService authenticatedUserService,
            PropertyImageStorageService propertyImageStorageService) {
        this.propertyService = propertyService;
        this.authenticatedUserService = authenticatedUserService;
        this.propertyImageStorageService = propertyImageStorageService;
    }

    @GetMapping("/propietario/propiedades")
    public String mostrarMisPropiedades(HttpSession session, Model model) {
        User propietario = authenticatedUserService.findUser(session).orElse(null);

        if (propietario == null) {
            return LOGIN_REDIRECT;
        }

        if (propietario.getRole() != UserRole.PROPIETARIO) {
            return HOME_REDIRECT;
        }

        model.addAttribute(
                "inmuebles",
                propertyService.getPropertiesForOwner(propietario));

        return "propiedades-propietario";
    }

    @GetMapping("/propiedades/nueva")
    public String mostrarFormulario(HttpSession session, Model model) {
        User usuario = authenticatedUserService.findUser(session).orElse(null);
        if (usuario == null) {
            return LOGIN_REDIRECT;
        }

        if (usuario.getRole() != UserRole.PROPIETARIO) {
            return HOME_REDIRECT;
        }

        model.addAttribute("tipos", Property.PropertyType.values());
        model.addAttribute(
                "complementosDisponibles",
                Property.Complement.values());
        model.addAttribute("modosReserva", Property.BookingMode.values());
        model.addAttribute(
                "politicasCancelacion",
                Property.PoliticaCancelacion.forNewPublications());
        model.addAttribute("edicion", false);
        model.addAttribute("habitaciones", List.of());

        return "publicar";
    }

    @GetMapping("/propietario/propiedades/{propertyId}/editar")
    public String mostrarFormularioEdicion(
            @PathVariable Long propertyId,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        User propietario = authenticatedUserService.findUser(session).orElse(null);
        if (propietario == null) {
            return LOGIN_REDIRECT;
        }
        if (propietario.getRole() != UserRole.PROPIETARIO) {
            return HOME_REDIRECT;
        }

        try {
            addFormOptions(model);
            model.addAttribute("edicion", true);
            Property inmueble = propertyService.getPropertyForOwner(propertyId, propietario);
            model.addAttribute("inmueble", inmueble);
            model.addAttribute("habitaciones", inmueble.getRooms());
            return "publicar";
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, exception.getMessage());
            return OWNER_PROPERTIES_REDIRECT;
        }
    }

    @PostMapping("/propiedades/nueva")
    public String publicar(
            @RequestParam String title,
            @RequestParam String country,
            @RequestParam String city,
            @RequestParam String postalCode,
            @RequestParam String address,
            @RequestParam Property.PropertyType type,
            @RequestParam int bedrooms,
            @RequestParam int beds,
            @RequestParam int bathrooms,
            @RequestParam int guestCapacity,
            @RequestParam(required = false)
                    Set<Property.Complement> complements,
            @RequestParam(required = false) List<MultipartFile> images,
            @RequestParam String description,
            @RequestParam(required = false) BigDecimal pricePerNight,
            @RequestParam(required = false) List<String> roomNames,
            @RequestParam(required = false) List<Integer> roomCapacities,
            @RequestParam(required = false) List<BigDecimal> roomPrices,
            @RequestParam Property.BookingMode bookingMode,
            @RequestParam Property.PoliticaCancelacion politicaCancelacion,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        User usuario = authenticatedUserService.findUser(session).orElse(null);
        if (usuario == null) {
            return LOGIN_REDIRECT;
        }

        if (usuario.getRole() != UserRole.PROPIETARIO) {
            return HOME_REDIRECT;
        }

        List<String> storedImagePaths = List.of();

        try {
            Property property = new Property(
                    new Property.Details(title, new Property.Location(country, city, postalCode, address),
                            type, new Property.Layout(bedrooms, beds, bathrooms, guestCapacity),
                            complements, description),
                    new Property.Offer(type == Property.PropertyType.HABITACION ? null : pricePerNight,
                            bookingMode, politicaCancelacion),
                    usuario);

            addRooms(property, roomNames, roomCapacities, roomPrices);

            storedImagePaths = propertyImageStorageService.storeImages(images);

            for (String imagePath : storedImagePaths) {
                property.addImagePath(imagePath);
            }

            propertyService.publish(property);
            return OWNER_PROPERTIES_REDIRECT;
        } catch (IllegalArgumentException exception) {
            propertyImageStorageService.deleteImages(storedImagePaths);
            redirectAttributes.addFlashAttribute(
                    ERROR_ATTRIBUTE,
                    exception.getMessage());
            return "redirect:/propiedades/nueva";
        }
    }

    @PostMapping("/propietario/propiedades/{propertyId}/editar")
    public String editar(
            @PathVariable Long propertyId,
            @RequestParam String title,
            @RequestParam String country,
            @RequestParam String city,
            @RequestParam String postalCode,
            @RequestParam String address,
            @RequestParam Property.PropertyType type,
            @RequestParam int bedrooms,
            @RequestParam int beds,
            @RequestParam int bathrooms,
            @RequestParam int guestCapacity,
            @RequestParam(required = false) Set<Property.Complement> complements,
            @RequestParam(required = false) List<String> imagePathsToRemove,
            @RequestParam(required = false) List<MultipartFile> images,
            @RequestParam String description,
            @RequestParam(required = false) BigDecimal pricePerNight,
            @RequestParam(required = false) List<String> roomNames,
            @RequestParam(required = false) List<Integer> roomCapacities,
            @RequestParam(required = false) List<BigDecimal> roomPrices,
            @RequestParam Property.BookingMode bookingMode,
            @RequestParam Property.PoliticaCancelacion politicaCancelacion,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        User propietario = authenticatedUserService.findUser(session).orElse(null);
        if (propietario == null) {
            return LOGIN_REDIRECT;
        }
        if (propietario.getRole() != UserRole.PROPIETARIO) {
            return HOME_REDIRECT;
        }

        List<String> storedImagePaths = List.of();
        try {
            List<String> previousImagePaths = List.copyOf(
                    propertyService.getPropertyForOwner(propertyId, propietario).getImagePaths());
            storedImagePaths = propertyImageStorageService.storeImages(images);
            Property updatedProperty = new Property(
                    new Property.Details(title, new Property.Location(country, city, postalCode, address),
                            type, new Property.Layout(bedrooms, beds, bathrooms, guestCapacity),
                            complements, description),
                    new Property.Offer(type == Property.PropertyType.HABITACION ? null : pricePerNight,
                            bookingMode, politicaCancelacion),
                    propietario);
            addRooms(updatedProperty, roomNames, roomCapacities, roomPrices);
            saveEditedProperty(propertyId, propietario, updatedProperty, imagePathsToRemove,
                    storedImagePaths, previousImagePaths);
            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "La propiedad se ha actualizado correctamente.");
            return OWNER_PROPERTIES_REDIRECT;
        } catch (IllegalArgumentException exception) {
            propertyImageStorageService.deleteImages(storedImagePaths);
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, exception.getMessage());
            return OWNER_PROPERTIES_REDIRECT + "/" + propertyId + "/editar";
        } catch (RuntimeException exception) {
            propertyImageStorageService.deleteImages(storedImagePaths);
            throw exception;
        }
    }

    private void saveEditedProperty(
            Long propertyId,
            User owner,
            Property updatedProperty,
            List<String> imagePathsToRemove,
            List<String> storedImagePaths,
            List<String> previousImagePaths) {
        Property savedProperty = propertyService.updateProperty(
                propertyId, owner, updatedProperty, imagePathsToRemove, storedImagePaths);
        List<String> removedImagePaths = previousImagePaths.stream()
                .filter(imagePath -> !savedProperty.getImagePaths().contains(imagePath))
                .toList();
        propertyImageStorageService.deleteImages(removedImagePaths);
    }

    @PostMapping("/propietario/propiedades/{propertyId}/borrar")
    public String borrar(
            @PathVariable Long propertyId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        User propietario = authenticatedUserService.findUser(session).orElse(null);
        if (propietario == null) {
            return LOGIN_REDIRECT;
        }
        if (propietario.getRole() != UserRole.PROPIETARIO) {
            return HOME_REDIRECT;
        }

        try {
            List<String> removedImagePaths = propertyService.deleteProperty(propertyId, propietario);
            propertyImageStorageService.deleteImages(removedImagePaths);
            redirectAttributes.addFlashAttribute("mensaje", "El inmueble se ha borrado correctamente.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, exception.getMessage());
        }
        return OWNER_PROPERTIES_REDIRECT;
    }

    private static void addFormOptions(Model model) {
        model.addAttribute("tipos", Property.PropertyType.values());
        model.addAttribute("complementosDisponibles", Property.Complement.values());
        model.addAttribute("modosReserva", Property.BookingMode.values());
        model.addAttribute("politicasCancelacion", Property.PoliticaCancelacion.values());
    }

    private static void addRooms(
            Property property,
            List<String> roomNames,
            List<Integer> roomCapacities,
            List<BigDecimal> roomPrices) {
        if (property.getType() != Property.PropertyType.HABITACION
                || (roomNames == null && roomCapacities == null && roomPrices == null)) {
            return;
        }
        if (roomNames == null || roomCapacities == null || roomPrices == null
                || roomNames.size() != roomCapacities.size()
                || roomNames.size() != roomPrices.size()
                || roomCapacities.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Completa nombre, capacidad y precio para cada habitación.");
        }
        for (int i = 0; i < roomNames.size(); i++) {
            property.addRoom(roomNames.get(i), roomCapacities.get(i), roomPrices.get(i));
        }
    }
}
