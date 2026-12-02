package es.uclm.Nester.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import es.uclm.Nester.domain.Property;
import es.uclm.Nester.service.PropertyService;

@Controller
public class HomeController {

    private final PropertyService propertyService;

    // Inyección por constructor
    public HomeController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    @GetMapping("/lista")
    public String listarInmuebles(Model model) {
        model.addAttribute("inmuebles", propertyService.obtenerTodos());
        return "lista";
    }

    @GetMapping("/")
    public String home(
            @RequestParam(required = false) String destino,
            @RequestParam(required = false) Property.PropertyType type,
            Model model) {
        
        // Buscador de la Issue #37
        model.addAttribute("inmuebles", propertyService.buscarAlojamiento(destino, type));
        model.addAttribute("tipos", Property.PropertyType.values());
        model.addAttribute("destinoBuscado", destino);
        model.addAttribute("tipoBuscado", type);
        
        // NOTA: Aquí faltarían las variables esPropietario, success y error 
        // si tus compañeros las gestionan aquí. Si no, ignóralo.
        
        return "home";
    }
}