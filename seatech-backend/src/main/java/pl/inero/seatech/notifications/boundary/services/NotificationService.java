package pl.inero.seatech.notifications.boundary.services;

import static pl.inero.seatech.auth.entity.Attributes.LOCALE_KEY;
import static pl.inero.seatech.config.WebSocketConfig.NOA_STATUS_UPDATES;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import io.netty.util.internal.StringUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import pl.inero.seatech.account.boundary.services.AccountService;
import pl.inero.seatech.auth.boundary.controllers.dto.KeycloakUserDTO;
import pl.inero.seatech.auth.boundary.controllers.dto.UserDTO;
import pl.inero.seatech.auth.boundary.mappers.UserMapper;
import pl.inero.seatech.auth.boundary.services.UserDataService;
import pl.inero.seatech.company.boundary.services.CompanyService;
import pl.inero.seatech.company.entity.Company;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaStatusUpdate;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.notifications.boundary.exceptions.NotificationException;
import pl.inero.seatech.notifications.control.repositories.NotificationRepository;
import pl.inero.seatech.notifications.entity.Notification;

@Service
@RequiredArgsConstructor
@Log
public class NotificationService {

    private final SimpMessagingTemplate messagingTemplate;
    private final UserDataService userDataService;
    private final NotificationRepository notificationRepository;
    private final EmailNotificationService emailNotificationService;
    private final AppProperties appProperties;
    private final AccountService accountService;
    private final MessageSource messageSource;
    private final CompanyService companyService;
    private final UserMapper userMapper;

    public void sendNoaStatusUpdateToRole(String message, String role, Noa noa, Entry entry) {
        sendNoaStatusUpdateToRole(message, role, noa, entry, null);
    }

    public void sendNoaStatusUpdateToRole(String message, String role, Noa noa, Entry entry,
                                          byte[] screenshotData) {
        List<UserDTO> users = userDataService.getUsersWithRole(role);
        users.forEach(user -> sendNoaStatusUpdateToUser(message, user.getBid(), user.getCompanyBid(), noa, entry,
            screenshotData));
    }

    public void sendNoaStatusUpdateToUser(String message, String userId, UUID companyBid, Noa noa, Entry entry) {
        sendNoaStatusUpdateToUser(message, userId, companyBid, noa, entry, null);
    }

    public void sendNoaStatusUpdateToUser(String message, String userId, UUID companyBid, Noa noa, Entry entry,
                                          byte[] screenshotData) {
        if (userId == null) {
            return;
        }
        KeycloakUserDTO user = userDataService.getKeycloakUser(userId);

        List<String> recipients = new ArrayList<>();
        boolean isPortStaffMember = userMapper.isPortStaffMember(userMapper.getUserRoles(user));
        boolean shouldIgnorePersonalEmail = appProperties.isIgnorePersonalEmailsToPortStaff() && isPortStaffMember;
        if (!shouldIgnorePersonalEmail) {
            recipients.add(user.getEmail());
        }
        addAdditionalRecipients(recipients, companyBid);

        Locale locale = user.getFirstAttribute(LOCALE_KEY) != null ? Locale.of(user.getFirstAttribute(LOCALE_KEY))
                : null;
        sendNoaStatusUpdateToUser(message, userId, recipients, noa, entry, locale, screenshotData);
    }

    private void sendNoaStatusUpdateToUser(String message, String userId, List<String> recipients, Noa noa, Entry entry,
                                           Locale locale, byte[] screenshotData) {
        try {
            Notification notification = saveAndSendNotification(message, userId, noa, entry, locale);
            if (appProperties.emailNotificationEnabled && !recipients.isEmpty()) {
                emailNotificationService.send(recipients, notification, locale, screenshotData);
            }
        } catch (Exception e) {
            log.warning("Error sending notification: " + e.getMessage());
        }
    }

    private void addAdditionalRecipients(List<String> recipients, UUID companyBid) {
        var company = companyService.getCompanyByBid(companyBid);
        if (company != null && company.getEmailAddress() != null) {
            recipients.add(company.getEmailAddress());
        }

        String portContactEmail = appProperties.getPortContactEmail();

        if (!StringUtil.isNullOrEmpty(portContactEmail) && appProperties.portEmailNotificationEnabled)
            recipients.add(portContactEmail);
    }

    private Notification saveAndSendNotification(String message, String userId, Noa noa, Entry entry, Locale locale) {
        Notification notification = new Notification();
        notification.setMessage(message);
        notification.setUserId(userId);
        notification.setNoa(noa);
        if (entry != null) {
            notification.setState(entry.getState());
        } else {
            notification.setState(null);
        }
        Notification savedNotification = notificationRepository.save(notification);

        var payload = NoaStatusUpdate.fromNotification(savedNotification, messageSource, locale);
        messagingTemplate.convertAndSendToUser(userId, NOA_STATUS_UPDATES, payload);
        return savedNotification;
    }

    public List<NoaStatusUpdate> getNotificationsForCurrentUser() {
        var userId = userDataService.getUserId();
        return notificationRepository.findAllByUserIdAndUnreadOrderByCreatedAtDesc(userId, true)
                .stream()
                .map(notification -> NoaStatusUpdate.fromNotification(notification, messageSource,
                        Locale.of(accountService.getCurrentUserLocale())))
                .toList();
    }

    public void markNotificationAsRead(Integer id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new NotificationException(HttpStatus.NOT_FOUND, "Notification not found"));
        notification.setUnread(false);
        notificationRepository.save(notification);
    }

    public void sendNoaStatusUpdateBasedOnIssuer(String message, String role, Noa noa, Entry entry,
                                                  byte[] screenshotData) {
        var currentUser = userDataService.get(UUID.fromString(userDataService.getUserId()));
        var issuer = entry.getIssuer();

        if (issuer == null) {
            sendNoaStatusUpdateToRole(message, role, noa, entry, screenshotData);
            return;
        }

        boolean currentUserIsPortStaff = currentUser != null && currentUser.isPortStaffMember();

        if (!currentUserIsPortStaff) {
            sendNoaStatusUpdateToRole(message, role, noa, entry, screenshotData);
        }
        else {
            List<String> recipients = new ArrayList<>();
            if (!appProperties.isIgnorePersonalEmailsToPortStaff()) {
                recipients.add(userDataService.getKeycloakUser(issuer.getUserId().toString()).getEmail());
            }
            sendNoaStatusUpdateToUser(message, issuer.getUserId().toString(), recipients, noa, entry, null, screenshotData);
        }

    }
}
