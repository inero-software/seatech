package pl.inero.seatech.web.boundary.controllers;

import static org.springframework.http.ResponseEntity.ok;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.thymeleaf.context.Context;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import pl.inero.commons.email.EmailService;
import pl.inero.seatech.web.boundary.controllers.dto.ContactUsRequest;

@RestController
@RequestMapping("/contact-us")
@RequiredArgsConstructor
public class ContactUsController {
    private final EmailService emailService;

    @PostMapping
    public ResponseEntity<Void> contactUs(@RequestBody @Valid ContactUsRequest req) {
        // for the purpose of user-free functionality
        Context context = new Context();
        context.setVariable("name", req.name());
        context.setVariable("email", req.email());
        context.setVariable("message", req.message());

        emailService.sendFromTemplateAsync(
                List.of("contact@inero.pl", "adrian.chojnacki@inero.pl"),
                "SeaTech - contact", "contactUs", context);

        return ok().build();
    }
}
