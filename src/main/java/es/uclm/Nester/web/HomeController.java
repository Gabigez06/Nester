package es.uclm.Nester.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import jakarta.servlet.http.HttpSession;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.service.PropertyService;
import es.uclm.Nester.service.WishlistService;
import es.uclm.Nester.service.AuthenticatedUserService;

@Controller
public class HomeController {

    private static final String PROPERTIES_ATTRIBUTE = "inmuebles";

    private final PropertyService propertyService;
    private final WishlistService wishlistService;
    private final AuthenticatedUserService authenticatedUserService;

    public HomeController(
            PropertyService propertyService,
            WishlistService wishlistService,
            AuthenticatedUserService authenticatedUserService) {
        this.propertyService = propertyService;
        this.wishlistService = wishlistService;
        this.authenticatedUserService = authenticatedUserService;
    }

    @GetMapping("/lista")
    public String listarInmuebles(HttpSession session, Model model) {
        model.addAttribute(PROPERTIES_ATTRIBUTE, propertyService.obtenerTodos());
        model.addAttribute("idsEnListaDeseos", getWishedIdsFromSession(session));
        return "lista";
    }

    @GetMapping("/")
    public String home(
            @RequestParam(required = false) String destino,
            @RequestParam(required = false) Property.PropertyType type,
            @RequestParam(required = false) Property.BookingMode bookingMode,
            @RequestParam(required = false)
                    Property.PoliticaCancelacion politicaCancelacion,
            @RequestParam(required = false)
                    Set<Property.Complement> complements,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate checkIn,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate checkOut,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Integer guests,
            HttpSession session,
            Model model) {

        Set<Property.Complement> selectedComplements = complements == null
                ? Set.of()
                : Set.copyOf(complements);

        try {
            model.addAttribute(
                    PROPERTIES_ATTRIBUTE,
                    propertyService.buscarAlojamiento(
                            destino,
                            type,
                            bookingMode,
                            politicaCancelacion,
                            selectedComplements,
                            checkIn,
                            checkOut,
                            minPrice,
                            maxPrice,
                            guests));
        } catch (IllegalArgumentException exception) {
            model.addAttribute("error", exception.getMessage());
            model.addAttribute(PROPERTIES_ATTRIBUTE, List.of());
        }

        model.addAttribute("tipos", Property.PropertyType.values());
        model.addAttribute("destinoBuscado", destino);
        model.addAttribute("tipoBuscado", type);
        model.addAttribute("bookingModes", Property.BookingMode.values());
        model.addAttribute("bookingModeBuscado", bookingMode);
        model.addAttribute(
                "politicasCancelacion",
                Property.PoliticaCancelacion.values());
        model.addAttribute("politicaCancelacionBuscada", politicaCancelacion);
        model.addAttribute(
                "complementosDisponibles",
                Property.Complement.values());
        model.addAttribute("complementosBuscados", selectedComplements);
        model.addAttribute("checkInBuscado", checkIn);
        model.addAttribute("checkOutBuscado", checkOut);
        model.addAttribute("minPriceBuscado", minPrice);
        model.addAttribute("maxPriceBuscado", maxPrice);
        model.addAttribute("guestsBuscados", guests);
        model.addAttribute("idsEnListaDeseos", getWishedIdsFromSession(session));

        return "home";
    }

    private Set<Long> getWishedIdsFromSession(HttpSession session) {
        User user = authenticatedUserService.findUser(session).orElse(null);
        if (user != null
                && user.getRole() == UserRole.INQUILINO) {
            return wishlistService.getWishedPropertyIds(user);
        }
        return Set.of();
    }
}
