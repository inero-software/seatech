package pl.inero.seatech.notifications.boundary.services;

import lombok.extern.java.Log;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import lombok.RequiredArgsConstructor;
import pl.inero.commons.email.EmailService;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.notifications.entity.Notification;

import java.util.Base64;
import java.util.List;
import java.util.Locale;

import static pl.inero.seatech.commons.utils.MessageUtils.getMessageOrDefault;
import static pl.inero.seatech.commons.utils.MessageUtils.translateSubstrings;

@Service
@Log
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
    private static final String CREDITS_WARNING_TEMPLATE = "creditsSystemWarning";

    public void send(List<String> recipients, Notification notification, Locale locale) {
        send(recipients, notification, locale, null);
    }

    public void send(List<String> recipients, Notification notification, Locale locale,
                     byte[] screenshotData) {
        String subject = subject(notification, locale);

        if (graphApiEmailEnabled) {
            sendViaGraphApi(sender, recipients, notification, subject, locale, screenshotData);
        } else {
            sendViaDefaultEmailService(recipients, notification, subject, locale, screenshotData);
        }
    }

    private void sendViaGraphApi(String sender, List<String> recipients, Notification notification,
                                 String subject, Locale locale, byte[] screenshotData) {
        Context context = buildContext(notification, locale, screenshotData);
        String content = templateEngine.process(NOTIFICATION_TEMPLATE, context);
        graphApiEmailService.sendEmail(sender, recipients, subject, content);
    }

    private void sendViaDefaultEmailService(List<String> recipients, Notification notification,
                                           String subject, Locale locale, byte[] screenshotData) {
        Context context = buildContext(notification, locale, screenshotData);
        emailService.sendFromTemplateAsync(recipients, subject, NOTIFICATION_TEMPLATE, context);
    }

    private Context buildContext(Notification notification, Locale locale, byte[] screenshotData) {
        Context context = new Context();
        context.setVariable("message", translateSubstrings(notification.getMessage(), locale, messageSource));
        context.setVariable("header", translateSubstrings("email.header", locale, messageSource));
        if (notification.getNoa() != null) {
            context.setVariable("clickHereText", translateSubstrings("email.clickHereText", locale, messageSource));
            context.setVariable("clickHereLink", buildClickHereLink(notification));
        }

        if (screenshotData != null && screenshotData.length > 0) {
            String base64Image = Base64.getEncoder().encodeToString(screenshotData);
            String imageDataUri = "data:image/png;base64," + base64Image;
            context.setVariable("screenshotImage", imageDataUri);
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

    public void sendCreditsWarning(List<String> recipients, String portName, String allThresholds, String balance, String dateTime) {
        String subject = String.format("[SeaTech %s] Vesselfinder API credits warning", portName);

        Context context = new Context();
        context.setVariable("portName", portName);
        context.setVariable("balance", balance);
        context.setVariable("dateTime", dateTime);
        context.setVariable("allThresholds", allThresholds);

        if (graphApiEmailEnabled) {
            String content = templateEngine.process(CREDITS_WARNING_TEMPLATE, context);
            graphApiEmailService.sendEmail(sender, recipients, subject, content);
        } else {
            emailService.sendFromTemplateAsync(recipients, subject, CREDITS_WARNING_TEMPLATE, context);
        }
    }
}
