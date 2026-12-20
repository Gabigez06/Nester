package es.uclm.Nester.web;

import java.util.Set;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import es.uclm.Nester.domain.Property;
import es.uclm.Nester.domain.User;
import es.uclm.Nester.service.PropertyService;
import es.uclm.Nester.service.WishlistService;

@Controller
public class HomeController {

    private final PropertyService propertyService;
    private final WishlistService wishlistService;

    public HomeController(
            PropertyService propertyService,
            WishlistService wishlistService) {
        this.propertyService = propertyService;
        this.wishlistService = wishlistService;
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
            HttpSession session,
            Model model) {

        model.addAttribute("inmuebles", propertyService.buscarAlojamiento(destino, type));
        model.addAttribute("tipos", Property.PropertyType.values());
        model.addAttribute("destinoBuscado", destino);
        model.addAttribute("tipoBuscado", type);
        model.addAttribute("idsEnListaDeseos", getWishedIdsFromSession(session));

        return "home";
    }

    private Set<Long> getWishedIdsFromSession(HttpSession session) {
        Object usuarioSesion = session.getAttribute("usuarioLogueado");
        if (usuarioSesion instanceof User user) {
            return wishlistService.getWishedPropertyIds(user);
        }
        return Set.of();
    }
}