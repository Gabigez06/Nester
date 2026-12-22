package es.uclm.Nester.web;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.uclm.Nester.domain.User;
import es.uclm.Nester.domain.User.UserRole;
import es.uclm.Nester.service.WishlistService;
import es.uclm.Nester.service.AuthenticatedUserService;

@Controller
public class WishlistController {

    private static final String LOGIN_REDIRECT = "redirect:/login";
    private static final String HOME_REDIRECT = "redirect:/";

    private final WishlistService wishlistService;
    private final AuthenticatedUserService authenticatedUserService;

    public WishlistController(
            WishlistService wishlistService,
            AuthenticatedUserService authenticatedUserService) {
        this.wishlistService = wishlistService;
        this.authenticatedUserService = authenticatedUserService;
    }

    @GetMapping("/lista-deseos")
    public String showWishlist(HttpSession session, Model model) {
        User user = authenticatedUserService.findUser(session).orElse(null);
        if (user == null) {
            return LOGIN_REDIRECT;
        }
        if (user.getRole() != UserRole.INQUILINO) {
            return HOME_REDIRECT;
        }

        model.addAttribute(
                "inmuebles",
                wishlistService.getPropertiesForUser(user));

        return "lista-deseos";
    }

    @PostMapping("/lista-deseos/{propertyId}/agregar")
    public String addProperty(
            @PathVariable Long propertyId,
            @RequestParam(required = false) String origen,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        User user = authenticatedUserService.findUser(session).orElse(null);
        if (user == null) {
            return LOGIN_REDIRECT;
        }
        if (user.getRole() != UserRole.INQUILINO) {
            return HOME_REDIRECT;
        }

        try {
            wishlistService.addProperty(user, propertyId);
            redirectAttributes.addFlashAttribute(
                    "success",
                    "Alojamiento añadido a tu lista de deseos.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }

        return redirectToOrigin(origen);
    }

    @PostMapping("/lista-deseos/{propertyId}/quitar")
    public String removeProperty(
            @PathVariable Long propertyId,
            @RequestParam(required = false) String origen,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        User user = authenticatedUserService.findUser(session).orElse(null);
        if (user == null) {
            return LOGIN_REDIRECT;
        }
        if (user.getRole() != UserRole.INQUILINO) {
            return HOME_REDIRECT;
        }

        try {
            wishlistService.removeProperty(user, propertyId);
            redirectAttributes.addFlashAttribute(
                    "success",
                    "Alojamiento eliminado de tu lista de deseos.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }

        return redirectToOrigin(origen);
    }

    private String redirectToOrigin(String origen) {
        if ("deseos".equals(origen)) {
            return "redirect:/lista-deseos";
        }
        if ("lista".equals(origen)) {
            return "redirect:/lista";
        }
        return HOME_REDIRECT;
    }
}
