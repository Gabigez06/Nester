package es.uclm.Nester.web;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import es.uclm.Nester.domain.User;
import es.uclm.Nester.service.WishlistService;

@Controller
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping("/lista-deseos")
    public String showWishlist(HttpSession session, Model model) {
        Object usuarioSesion = session.getAttribute("usuarioLogueado");

        if (!(usuarioSesion instanceof User user)) {
            return "redirect:/login";
        }

        model.addAttribute(
                "inmuebles",
                wishlistService.getOrCreateForUser(user).getProperties());

        return "lista-deseos";
    }
}