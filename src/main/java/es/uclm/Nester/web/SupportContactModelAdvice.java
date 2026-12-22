package es.uclm.nester.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(assignableTypes = AccountSupportController.class)
public class SupportContactModelAdvice {

    private final String supportEmail;

    public SupportContactModelAdvice(@Value("${nester.support.to}") String supportEmail) {
        this.supportEmail = supportEmail;
    }

    @ModelAttribute("supportEmail")
    public String supportEmail() {
        return supportEmail;
    }
}
