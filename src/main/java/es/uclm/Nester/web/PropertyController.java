package es.uclm.nester.web;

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

import es.uclm.nester.domain.Property;
import es.uclm.nester.domain.User;
import es.uclm.nester.domain.User.UserRole;
import es.uclm.nester.service.AuthenticatedUserService;
import es.uclm.nester.service.PropertyImageStorageService;
import es.uclm.nester.service.PropertyService;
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
        if (usuario == null || usuario.getRole() != UserRole.PROPIETARIO) {
            return usuario == null ? "redirect:/login" : "redirect:/";
        }

        model.addAttribute("tipos", Property.PropertyType.values());
        model.addAttribute(
                "complementosDisponibles",
                Property.Complement.values());
        model.addAttribute("modosReserva", Property.BookingMode.values());
        model.addAttribute(
                "politicasCancelacion",
                Property.PoliticaCancelacion.values());

        return "publicar";
    }

    @GetMapping("/propietario/propiedades/{propertyId}/editar")
    public String mostrarFormularioEdicion(
            @PathVariable Long propertyId,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        User propietario = authenticatedUserService.findUser(session).orElse(null);
        if (propietario == null || propietario.getRole() != UserRole.PROPIETARIO) {
            return propietario == null ? "redirect:/login" : "redirect:/";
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
        if (usuario == null || usuario.getRole() != UserRole.PROPIETARIO) {
            return usuario == null ? "redirect:/login" : "redirect:/";
        }

        List<String> storedImagePaths = List.of();

        try {
            validateRoomParameters(roomNames, roomCapacities, roomPrices);

            Property property = new Property(
                    new Property.Identity(title, country, city, postalCode, address, type),
                    new Property.Capacity(bedrooms, beds, bathrooms, guestCapacity, complements),
                    new Property.Offer(description, pricePerNight),
                    usuario,
                    bookingMode,
                    politicaCancelacion);

            storedImagePaths = publishProperty(property, roomNames, roomCapacities, roomPrices, images);
            return "redirect:/propietario/propiedades";
        } catch (IllegalArgumentException exception) {
            return handlePublicationFailure(exception, storedImagePaths, redirectAttributes);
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
        if (propietario == null || propietario.getRole() != UserRole.PROPIETARIO) {
            return propietario == null ? "redirect:/login" : "redirect:/";
        }

        try {
            performEdit(new PropertyEditCommand(
                    propertyId,
                    propietario,
                    new PropertyFormData(
                            new Property.Identity(title, country, city, postalCode, address, type),
                            new Property.Capacity(bedrooms, beds, bathrooms, guestCapacity, complements),
                            new Property.Offer(description, pricePerNight),
                            bookingMode,
                            politicaCancelacion),
                    imagePathsToRemove,
                    images,
                    new RoomData(roomNames, roomCapacities, roomPrices)));
            redirectAttributes.addFlashAttribute("mensaje", "La propiedad se ha actualizado correctamente.");
            return "redirect:/propietario/propiedades";
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/propietario/propiedades/" + propertyId + "/editar";
        }
    }

    private void performEdit(PropertyEditCommand command) {
        List<String> storedImagePaths = List.of();
        try {
            validateRoomParameters(
                    command.rooms().names(), command.rooms().capacities(), command.rooms().prices());
            List<String> previousImagePaths = List.copyOf(
                    propertyService.getPropertyForOwner(
                            command.propertyId(), command.owner()).getImagePaths());
            storedImagePaths = propertyImageStorageService.storeImages(command.images());
            Property updatedProperty = new Property(
                    command.propertyData().identity(),
                    command.propertyData().capacity(),
                    command.propertyData().offer(),
                    command.owner(),
                    command.propertyData().bookingMode(),
                    command.propertyData().cancellationPolicy());
            addRooms(
                    updatedProperty,
                    command.rooms().names(),
                    command.rooms().capacities(),
                    command.rooms().prices());
            updatePropertyAndImages(
                    command.propertyId(),
                    command.owner(),
                    updatedProperty,
                    command.imagePathsToRemove(),
                    storedImagePaths,
                    previousImagePaths);
        } catch (RuntimeException exception) {
            propertyImageStorageService.deleteImages(storedImagePaths);
            throw exception;
        }
    }

    private record PropertyEditCommand(
            Long propertyId,
            User owner,
            PropertyFormData propertyData,
            List<String> imagePathsToRemove,
            List<MultipartFile> images,
            RoomData rooms) {
    }

    private record PropertyFormData(
            Property.Identity identity,
            Property.Capacity capacity,
            Property.Offer offer,
            Property.BookingMode bookingMode,
            Property.PoliticaCancelacion cancellationPolicy) {
    }

    private record RoomData(
            List<String> names,
            List<Integer> capacities,
            List<BigDecimal> prices) {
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

    private List<String> publishProperty(
            Property property,
            List<String> roomNames,
            List<Integer> roomCapacities,
            List<BigDecimal> roomPrices,
            List<MultipartFile> images) {
        addRooms(property, roomNames, roomCapacities, roomPrices);
        List<String> storedImagePaths = propertyImageStorageService.storeImages(images);
        storedImagePaths.forEach(property::addImagePath);
        propertyService.publish(property);
        return storedImagePaths;
    }

    private void updatePropertyAndImages(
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

    private String handlePublicationFailure(
            IllegalArgumentException exception,
            List<String> storedImagePaths,
            RedirectAttributes redirectAttributes) {
        propertyImageStorageService.deleteImages(storedImagePaths);
        redirectAttributes.addFlashAttribute("error", exception.getMessage());
        return "redirect:/propiedades/nueva";
    }

}
