package pl.inero.seatech.notification.boundary.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.reactive.function.client.WebClient;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import pl.inero.seatech.TestsConfig;
import pl.inero.seatech.auth.boundary.controllers.dto.KeycloakUserDTO;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.company.entity.Company;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaStatusUpdate;
import pl.inero.seatech.noa.control.repositories.NoaRepository;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.NoaState;
import pl.inero.seatech.notifications.boundary.services.NotificationService;
import pl.inero.seatech.notifications.control.repositories.NotificationRepository;
import pl.inero.seatech.notifications.entity.Notification;
import pl.inero.seatech.util.TestDataInitializer;
import reactor.core.publisher.Mono;

@SpringBootTest
@Import(TestsConfig.class)
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
public class NotificationServiceTest {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private TestDataInitializer testDataInitializer;

    @Autowired
    private NoaRepository noaRepository;

    @Autowired
    private WebClient webClient;

    @BeforeEach
    public void setUp() {
        final var uriSpecMock = mock(WebClient.RequestHeadersUriSpec.class);
        final var requestHeadersSpec = mock(WebClient.RequestHeadersSpec.class);
        final var responseSpec = mock(WebClient.ResponseSpec.class);

        when(webClient.get()).thenReturn(uriSpecMock);
        when(uriSpecMock.uri(anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);

        when(responseSpec.bodyToMono(KeycloakUserDTO.class))
                .thenReturn(Mono.just(testDataInitializer.getKeycloakUserDto()));
        when(responseSpec.bodyToMono(any(ParameterizedTypeReference.class)))
                .thenReturn(Mono.just(List.of(testDataInitializer.getKeycloakUserDto())));
    }

    @AfterAll
    public static void cleanup(@Autowired NotificationRepository notificationRepository,
                               @Autowired NoaRepository noaRepository) {
        notificationRepository.deleteAll();
        noaRepository.deleteAll();
    }

    @Test
    public void givenCurrentUser_whenGetNotifications_thenNotificationsAreReturned() {
        // given
        UserData currentUser = testDataInitializer.getFirstSavedUserData();
        Noa savedNoa = noaRepository.save(testDataInitializer.constructNoa());

        // When the email string is empty the method won't send an email
        notificationService.sendNoaStatusUpdateToUser("Test message", String.valueOf(currentUser.getUserId()), SafeAccess.getOrNull(currentUser.getCompany(), Company::getBid), savedNoa, savedNoa.getCurrentEntry());

        // when
        List<NoaStatusUpdate> notifications = notificationService.getNotificationsForCurrentUser();

        // then
        assertThat(notifications).isNotEmpty();
        assertThat(notifications.getFirst().noaBid()).isEqualTo(savedNoa.getBid());
    }

    @Test
    public void givenNotificationId_whenMarkAsRead_thenNotificationIsMarkedAsRead() {
        // given
        NoaStatusUpdate payload = NoaStatusUpdate.builder()
                .message("Test message")
                .state(NoaState.SUBMITTED)
                .build();
        Notification notification = notificationRepository
                .save(Notification.fromNoaStatusUpdate(payload, null, UUID.randomUUID().toString()));

        // when
        notificationService.markNotificationAsRead(notification.getId());

        // then
        Notification updatedNotification = notificationRepository.findById(notification.getId()).orElseThrow();
        assertThat(updatedNotification.isUnread()).isFalse();
    }
}
