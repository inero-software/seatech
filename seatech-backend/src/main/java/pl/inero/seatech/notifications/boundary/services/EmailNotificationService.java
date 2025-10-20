package pl.inero.seatech.notifications.boundary.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import lombok.RequiredArgsConstructor;
import pl.inero.commons.email.EmailService;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.notifications.entity.Notification;

import java.util.List;
import java.util.Locale;

import static pl.inero.seatech.commons.utils.MessageUtils.getMessageOrDefault;
import static pl.inero.seatech.commons.utils.MessageUtils.translateSubstrings;

@Service
@RequiredArgsConstructor
public class EmailNotificationService {

    @Value("${graphapi.email.notification.enabled}")
    private boolean graphApiEmailEnabled;

    @Value("${graphapi.email.notification.sender}")
    private String sender;

    private final EmailService emailService;
    private final GraphApiEmailService graphApiEmailService;
    private final TemplateEngine templateEngine;
    private final AppProperties appProperties;
    private final MessageSource messageSource;

    private static final String NOTIFICATION_TEMPLATE = "notification";

    public void send(List<String> recipients, Notification notification, Locale locale) {
        String subject = subject(notification, locale);

        if (graphApiEmailEnabled) {
            sendViaGraphApi(sender, recipients, notification, subject, locale);
        } else {
            sendViaDefaultEmailService(recipients, notification, subject, locale);
        }
    }

    private void sendViaGraphApi(String sender, List<String> recipients, Notification notification, String subject, Locale locale) {
        String content = buildFromTemplate(notification, locale);
        graphApiEmailService.sendEmail(sender, recipients, subject, content);
    }

    private void sendViaDefaultEmailService(List<String> recipients, Notification notification, String subject, Locale locale) {
        Context context = buildContext(notification, locale);
        emailService.sendFromTemplateAsync(recipients, subject, NOTIFICATION_TEMPLATE, context);
    }

    private String buildFromTemplate(Notification notification, Locale locale) {
        Context context = buildContext(notification, locale);
        return templateEngine.process(NOTIFICATION_TEMPLATE, context);
    }

    private Context buildContext(Notification notification, Locale locale) {
        Context context = new Context();
        context.setVariable("message", translateSubstrings(notification.getMessage(), locale, messageSource));
        context.setVariable("header", translateSubstrings("email.header", locale, messageSource));
        if (notification.getNoa() != null) {
            context.setVariable("clickHereText", translateSubstrings("email.clickHereText", locale, messageSource));
            context.setVariable("clickHereLink", buildClickHereLink(notification));
        }
        return context;
    }

    private String subject(Notification notification, Locale locale) {
        if (notification.getNoa() == null) {
            return getMessageOrDefault("email.header", "Seatech notification", locale, messageSource);
        }
        var berthNumber = notification.getNoa().getBerthNumber();
        String state = getMessageOrDefault("state." + notification.getState().toString().toLowerCase(), notification.getState().toString(), locale, messageSource);
        return berthNumber != null ? "NoA " + berthNumber + ": " + state : "NoA: " + state;
    }

    private String buildClickHereLink(Notification notification) {
        return appProperties.frontEndUrl + "/noa?bid=" + notification.getNoa().getBid();
    }
}
