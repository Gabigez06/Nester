package es.uclm.Nester.web;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MultipartFile;

import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.service.PropertyService;
import es.uclm.Nester.service.AuthenticatedUserService;
import es.uclm.Nester.service.PropertyImageStorageService;

@Controller
public class PropertyController {

    private static final String LOGIN_REDIRECT = "redirect:/login";
    private static final String HOME_REDIRECT = "redirect:/";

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

        return "publicar";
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
            return LOGIN_REDIRECT;
        }

        if (usuario.getRole() != UserRole.PROPIETARIO) {
            return HOME_REDIRECT;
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
            return "redirect:/lista";
        } catch (IllegalArgumentException exception) {
            propertyImageStorageService.deleteImages(storedImagePaths);
            redirectAttributes.addFlashAttribute(
                    "error",
                    exception.getMessage());
            return "redirect:/propiedades/nueva";
        }
    }
}
