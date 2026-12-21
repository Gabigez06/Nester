package es.uclm.Nester.web;

import java.util.Set;

import jakarta.servlet.http.HttpSession;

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
        model.addAttribute("inmuebles", propertyService.obtenerTodos());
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
            HttpSession session,
            Model model) {

        Set<Property.Complement> selectedComplements = complements == null
                ? Set.of()
                : Set.copyOf(complements);

        model.addAttribute(
                "inmuebles",
                propertyService.buscarAlojamiento(
                        destino,
                        type,
                        bookingMode,
                        politicaCancelacion,
                        selectedComplements));
        model.addAttribute("tipos", Property.PropertyType.values());
        model.addAttribute("destinoBuscado", destino);
        model.addAttribute("tipoBuscado", type);
        model.addAttribute("bookingModes", Property.BookingMode.values());
        model.addAttribute("bookingModeBuscado", bookingMode);
        model.addAttribute(
                "politicasCancelacion",
                Property.PoliticaCancelacion.values());
        model.addAttribute(
                "politicaCancelacionBuscada",
                politicaCancelacion);
        model.addAttribute(
                "complementosDisponibles",
                Property.Complement.values());
        model.addAttribute("complementosBuscados", selectedComplements);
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
