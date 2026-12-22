package es.uclm.Nester.web;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.service.AuthenticatedUserService;
import es.uclm.Nester.service.PropertyImageStorageService;
import es.uclm.Nester.service.PropertyService;
import jakarta.servlet.http.HttpSession;

@Controller
public class PropertyController {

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
            return "redirect:/login";
        }

        if (propietario.getRole() != UserRole.PROPIETARIO) {
            return "redirect:/";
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
            return "redirect:/login";
        }

        if (usuario.getRole() != UserRole.PROPIETARIO) {
            return "redirect:/";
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
            return "redirect:/login";
        }
        if (propietario.getRole() != UserRole.PROPIETARIO) {
            return "redirect:/";
        }

        try {
            addFormOptions(model);
            model.addAttribute("edicion", true);
            Property inmueble = propertyService.getPropertyForOwner(propertyId, propietario);
            model.addAttribute("inmueble", inmueble);
            model.addAttribute("habitaciones", inmueble.getRooms());
            return "publicar";
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/propietario/propiedades";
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
            @RequestParam BigDecimal pricePerNight,
            @RequestParam(required = false) List<String> roomNames,
            @RequestParam(required = false) List<Integer> roomCapacities,
            @RequestParam(required = false) List<BigDecimal> roomPrices,
            @RequestParam Property.BookingMode bookingMode,
            @RequestParam Property.PoliticaCancelacion politicaCancelacion,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        User usuario = authenticatedUserService.findUser(session).orElse(null);
        if (usuario == null) {
            return "redirect:/login";
        }

        if (usuario.getRole() != UserRole.PROPIETARIO) {
            return "redirect:/";
        }

        List<String> storedImagePaths = List.of();

        try {
            boolean noRooms = roomNames == null
                    && roomCapacities == null
                    && roomPrices == null;
            if (!noRooms
                    && (roomNames == null
                            || roomCapacities == null
                            || roomPrices == null
                            || roomNames.size() != roomCapacities.size()
                            || roomNames.size() != roomPrices.size())) {
                throw new IllegalArgumentException(
                        "Completa nombre, capacidad y precio para cada habitación.");
            }

            Property property = new Property(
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
                    usuario,
                    bookingMode,
                    politicaCancelacion);

            if (!noRooms) {
                for (int i = 0; i < roomNames.size(); i++) {
                    property.addRoom(
                            roomNames.get(i),
                            roomCapacities.get(i),
                            roomPrices.get(i));
                }
            }

            storedImagePaths = propertyImageStorageService.storeImages(images);

            for (String imagePath : storedImagePaths) {
                property.addImagePath(imagePath);
            }

            propertyService.publish(property);
            return "redirect:/propietario/propiedades";
        } catch (IllegalArgumentException exception) {
            propertyImageStorageService.deleteImages(storedImagePaths);
            redirectAttributes.addFlashAttribute(
                    "error",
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
            @RequestParam BigDecimal pricePerNight,
            @RequestParam(required = false) List<String> roomNames,
            @RequestParam(required = false) List<Integer> roomCapacities,
            @RequestParam(required = false) List<BigDecimal> roomPrices,
            @RequestParam Property.BookingMode bookingMode,
            @RequestParam Property.PoliticaCancelacion politicaCancelacion,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        User propietario = authenticatedUserService.findUser(session).orElse(null);
        if (propietario == null) {
            return "redirect:/login";
        }
        if (propietario.getRole() != UserRole.PROPIETARIO) {
            return "redirect:/";
        }

        List<String> storedImagePaths = List.of();
        try {
            validateRoomParameters(roomNames, roomCapacities, roomPrices);
            List<String> previousImagePaths = List.copyOf(
                    propertyService.getPropertyForOwner(propertyId, propietario).getImagePaths());
            storedImagePaths = propertyImageStorageService.storeImages(images);
            Property updatedProperty = new Property(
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
                    propietario,
                    bookingMode,
                    politicaCancelacion);
            addRooms(updatedProperty, roomNames, roomCapacities, roomPrices);
            Property savedProperty = propertyService.updateProperty(
                    propertyId,
                    propietario,
                    updatedProperty,
                    imagePathsToRemove,
                    storedImagePaths);
            List<String> removedImagePaths = previousImagePaths.stream()
                    .filter(imagePath -> !savedProperty.getImagePaths().contains(imagePath))
                    .toList();
            propertyImageStorageService.deleteImages(removedImagePaths);
            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "La propiedad se ha actualizado correctamente.");
            return "redirect:/propietario/propiedades";
        } catch (IllegalArgumentException exception) {
            propertyImageStorageService.deleteImages(storedImagePaths);
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/propietario/propiedades/" + propertyId + "/editar";
        } catch (RuntimeException exception) {
            propertyImageStorageService.deleteImages(storedImagePaths);
            throw exception;
        }
    }

    @PostMapping("/propietario/propiedades/{propertyId}/borrar")
    public String borrar(
            @PathVariable Long propertyId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        User propietario = authenticatedUserService.findUser(session).orElse(null);
        if (propietario == null) {
            return "redirect:/login";
        }
        if (propietario.getRole() != UserRole.PROPIETARIO) {
            return "redirect:/";
        }

        try {
            List<String> removedImagePaths = propertyService.deleteProperty(propertyId, propietario);
            propertyImageStorageService.deleteImages(removedImagePaths);
            redirectAttributes.addFlashAttribute("mensaje", "El inmueble se ha borrado correctamente.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/propietario/propiedades";
    }

    private static void addFormOptions(Model model) {
        model.addAttribute("tipos", Property.PropertyType.values());
        model.addAttribute("complementosDisponibles", Property.Complement.values());
        model.addAttribute("modosReserva", Property.BookingMode.values());
        model.addAttribute("politicasCancelacion", Property.PoliticaCancelacion.values());
    }

    private static void validateRoomParameters(
            List<String> roomNames,
            List<Integer> roomCapacities,
            List<BigDecimal> roomPrices) {
        boolean noRooms = roomNames == null && roomCapacities == null && roomPrices == null;
        if (!noRooms
                && (roomNames == null
                        || roomCapacities == null
                        || roomPrices == null
                        || roomNames.size() != roomCapacities.size()
                        || roomNames.size() != roomPrices.size())) {
            throw new IllegalArgumentException(
                    "Completa nombre, capacidad y precio para cada habitación.");
        }
    }

    private static void addRooms(
            Property property,
            List<String> roomNames,
            List<Integer> roomCapacities,
            List<BigDecimal> roomPrices) {
        if (roomNames == null) {
            return;
        }
        for (int i = 0; i < roomNames.size(); i++) {
            property.addRoom(roomNames.get(i), roomCapacities.get(i), roomPrices.get(i));
        }
    }
}
