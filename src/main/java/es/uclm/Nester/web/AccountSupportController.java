package es.uclm.Nester.web;

import java.io.Serializable;
import java.util.UUID;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.WebUtils;

import es.uclm.Nester.service.AccountSupportService;
import es.uclm.Nester.service.EmailLoginService.PendingLogin;

@Controller
public class AccountSupportController {

    private static final Logger LOGGER = LoggerFactory.getLogger(AccountSupportController.class);
    private static final String RECEIPT = "accountSupportReceipt";
    private static final String SUPPORT_REFERENCE = "supportReference";
    private static final String VIEW = "ayuda-acceso";
    private static final String SUPPORT_REDIRECT = "redirect:/login/ayuda";

    private final AccountSupportService support;

    public AccountSupportController(AccountSupportService support) {
        this.support = support;
    }

    @GetMapping("/login/ayuda")
    public String showForm(
            @SessionAttribute(name = UserController.PENDING_LOGIN, required = false) PendingLogin pending,
            HttpSession session, HttpServletResponse response, Model model) {
        response.setHeader("Cache-Control", "no-store");
        support.findPendingEmail(pending).ifPresent(accountEmail -> {
            model.addAttribute("accountEmail", accountEmail);
            if (!model.containsAttribute(SUPPORT_REFERENCE)) {
                model.addAttribute(SUPPORT_REFERENCE, findReference(session, pending));
            }
        });
        return VIEW;
    }

    @PostMapping("/login/ayuda")
    public String submit(
            @SessionAttribute(name = UserController.PENDING_LOGIN, required = false) PendingLogin pending,
            @RequestParam(defaultValue = "") String contactEmail,
            @RequestParam(defaultValue = "") String description,
            @RequestParam(defaultValue = "") String subject,
            @RequestParam(defaultValue = "false") boolean accountHelp,
            HttpSession session, HttpServletResponse response, Model model, RedirectAttributes redirectAttributes) {
        response.setHeader("Cache-Control", "no-store");
        synchronized (WebUtils.getSessionMutex(session)) {
            String accountEmail = support.findPendingEmail(pending).orElse(null);
            if (accountHelp && accountEmail == null) {
                return restartLogin(redirectAttributes);
            }

            if (accountEmail != null && findReference(session, pending) != null) {
                return SUPPORT_REDIRECT;
            }

            try {
                String reference = support.sendRequest(accountEmail, contactEmail, description, subject);
                if (accountEmail != null) {
                    session.setAttribute(RECEIPT, new SupportReceipt(pending.flowId(), reference));
                }
                redirectAttributes.addFlashAttribute(SUPPORT_REFERENCE, reference);
                return SUPPORT_REDIRECT;
            } catch (IllegalArgumentException exception) {
                model.addAttribute("validationError", exception.getMessage());
            } catch (MailException exception) {
                LOGGER.warn("No se pudo enviar una solicitud de ayuda de acceso.");
                model.addAttribute("deliveryError", true);
            }

            model.addAttribute("accountEmail", accountEmail);
            model.addAttribute("contactEmail", contactEmail);
            model.addAttribute("description", description);
            model.addAttribute("subject", subject);
            return VIEW;
        }
    }

    private static String findReference(HttpSession session, PendingLogin pending) {
        if (session.getAttribute(RECEIPT) instanceof SupportReceipt receipt
                && pending.flowId().equals(receipt.flowId())) {
            return receipt.reference();
        }
        return null;
    }

    private static String restartLogin(RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error",
                "La verificación ha caducado. Vuelve a introducir tu correo y contraseña.");
        return "redirect:/login";
    }

    private record SupportReceipt(UUID flowId, String reference) implements Serializable {
    }
}
