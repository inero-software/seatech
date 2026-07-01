package pl.inero.seatech.notifications.boundary.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.IContext;
import pl.inero.commons.email.EmailService;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.NoaState;
import pl.inero.seatech.notifications.entity.Notification;

import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EmailNotificationService}.
 *
 * <p>Two paths are covered:
 * <ul>
 *   <li><b>Graph API</b> – used in production ({@code graphapi.email.notification.enabled=true}).
 *       {@link GraphApiEmailService} is mocked so no real Microsoft credentials are needed.</li>
 *   <li><b>Default (SMTP)</b> – used locally ({@code graphapi.email.notification.enabled=false}).
 *       {@link EmailService} is mocked.</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class EmailNotificationServiceTest {

    // -----------------------------------------------------------------------
    // Shared constants
    // -----------------------------------------------------------------------

    private static final String SENDER           = "sender@test.example.com";
    private static final List<String> RECIPIENTS = List.of("recipient@test.example.com");
    private static final Locale LOCALE           = Locale.ENGLISH;
    private static final String RENDERED_HTML    = "<html>rendered email content</html>";

    // -----------------------------------------------------------------------
    // Mocks / dependencies
    // -----------------------------------------------------------------------

    /** Default (SMTP) email service — used when Graph API is disabled (local env). */
    @Mock
    private EmailService emailService;

    /** Graph API email service — used when Graph API is enabled (production). */
    @Mock
    private GraphApiEmailService graphApiEmailService;

    @Mock
    private TemplateEngine templateEngine;

    @Mock
    private MessageSource messageSource;

    /**
     * Real {@link AppProperties} instance so that {@code appProperties.frontEndUrl}
     * (a public field) resolves to its default value instead of null (which would
     * happen with a Mockito proxy).
     */
    private AppProperties appProperties;

    private EmailNotificationService service;

    // -----------------------------------------------------------------------
    // Setup
    // -----------------------------------------------------------------------

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties(); // frontEndUrl defaults to "http://localhost:4200"

        service = new EmailNotificationService(
                emailService, graphApiEmailService, templateEngine, appProperties, messageSource);

        ReflectionTestUtils.setField(service, "sender", SENDER);

        // By default the MessageSource has no translations → getMessageOrDefault falls back
        // to the provided default value (key or literal string).
        lenient().when(messageSource.getMessage(anyString(), any(), any(Locale.class)))
                .thenThrow(new NoSuchMessageException("key"));

        // TemplateEngine always returns pre-rendered HTML in tests (no template files needed).
        lenient().when(templateEngine.process(anyString(), any(IContext.class)))
                .thenReturn(RENDERED_HTML);
    }

    // -----------------------------------------------------------------------
    // Helper factories
    // -----------------------------------------------------------------------

    private Notification notificationWithoutNoa(NoaState state) {
        Notification n = new Notification();
        n.setMessage("notification.test.message");
        n.setState(state);
        return n;
    }

    private Notification notificationWithNoa(NoaState state, String berthNumber) {
        Noa noa = new Noa();
        noa.setBerthNumber(berthNumber);

        Notification n = new Notification();
        n.setMessage("notification.test.message");
        n.setState(state);
        n.setNoa(noa);
        return n;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Graph API path  (graphApiEmailEnabled = true)
    // ═══════════════════════════════════════════════════════════════════════

    @Nested
    class WhenGraphApiEnabled {

        @BeforeEach
        void enableGraphApi() {
            ReflectionTestUtils.setField(service, "graphApiEmailEnabled", true);
        }

        // --- send(notification) routing ---

        @Test
        void send_routesToGraphApiService_andNeverTouchesDefaultEmailService() {
            service.send(RECIPIENTS, notificationWithoutNoa(NoaState.CONFIRMED), LOCALE);

            verify(graphApiEmailService).sendEmail(eq(SENDER), eq(RECIPIENTS), anyString(), eq(RENDERED_HTML));
            verifyNoInteractions(emailService);
        }

        @Test
        void send_withScreenshotBytes_routesToGraphApiService() {
            byte[] screenshot = new byte[]{10, 20, 30, 40};

            service.send(RECIPIENTS, notificationWithoutNoa(NoaState.CONFIRMED), LOCALE, screenshot);

            verify(graphApiEmailService).sendEmail(eq(SENDER), eq(RECIPIENTS), anyString(), eq(RENDERED_HTML));
        }

        /**
         * Guards against a NullPointerException when {@code screenshotData} is {@code null}:
         * the three-arg {@code send()} overload passes {@code null} as the screenshot, which
         * previously caused an NPE in the log statement inside {@code sendViaGraphApi()}.
         */
        @Test
        void send_withNullScreenshot_doesNotThrowNullPointerException() {
            assertThatCode(() ->
                    service.send(RECIPIENTS, notificationWithoutNoa(NoaState.CONFIRMED), LOCALE, null))
                    .doesNotThrowAnyException();

            verify(graphApiEmailService).sendEmail(eq(SENDER), eq(RECIPIENTS), anyString(), eq(RENDERED_HTML));
        }

        // --- sendCreditsWarning routing ---

        @Test
        void sendCreditsWarning_routesToGraphApiService_andNeverTouchesDefaultEmailService() {
            service.sendCreditsWarning(RECIPIENTS, "TestPort", "400,100,20", "250", "2026-03-26T10:00");

            verify(graphApiEmailService).sendEmail(
                    eq(SENDER),
                    eq(RECIPIENTS),
                    contains("TestPort"),   // subject must mention the port name
                    eq(RENDERED_HTML)
            );
            verifyNoInteractions(emailService);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Default (SMTP) path  (graphApiEmailEnabled = false)
    // ═══════════════════════════════════════════════════════════════════════

    @Nested
    class WhenGraphApiDisabled {

        @BeforeEach
        void disableGraphApi() {
            ReflectionTestUtils.setField(service, "graphApiEmailEnabled", false);
        }

        // --- send(notification) routing ---

        @Test
        void send_routesToDefaultEmailService_andNeverTouchesGraphApiService() {
            service.send(RECIPIENTS, notificationWithoutNoa(NoaState.CONFIRMED), LOCALE);

            verify(emailService).sendFromTemplateAsync(
                    eq(RECIPIENTS), anyString(), eq("notification"), any());
            verifyNoInteractions(graphApiEmailService);
        }

        @Test
        void send_withScreenshotBytes_routesToDefaultEmailService() {
            byte[] screenshot = new byte[]{10, 20, 30, 40};

            service.send(RECIPIENTS, notificationWithoutNoa(NoaState.CONFIRMED), LOCALE, screenshot);

            verify(emailService).sendFromTemplateAsync(
                    eq(RECIPIENTS), anyString(), eq("notification"), any());
            verifyNoInteractions(graphApiEmailService);
        }

        // --- sendCreditsWarning routing ---

        @Test
        void sendCreditsWarning_routesToDefaultEmailService_andNeverTouchesGraphApiService() {
            service.sendCreditsWarning(RECIPIENTS, "TestPort", "400,100,20", "250", "2026-03-26T10:00");

            verify(emailService).sendFromTemplateAsync(
                    eq(RECIPIENTS),
                    contains("TestPort"),   // subject must mention the port name
                    eq("creditsSystemWarning"),
                    any()
            );
            verifyNoInteractions(graphApiEmailService);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Subject-line generation
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Uses the default (SMTP) path so the subject can be captured via
     * {@code emailService.sendFromTemplateAsync()} without needing a Graph API setup.
     */
    @Nested
    class SubjectGeneration {

        @BeforeEach
        void useDefaultPath() {
            ReflectionTestUtils.setField(service, "graphApiEmailEnabled", false);
        }

        @Test
        void send_withNoNoA_producesDefaultFallbackSubject() {
            // "email.header" key not found → falls back to "Seatech notification"
            ArgumentCaptor<String> subjectCaptor = ArgumentCaptor.forClass(String.class);

            service.send(RECIPIENTS, notificationWithoutNoa(NoaState.CONFIRMED), LOCALE);

            verify(emailService).sendFromTemplateAsync(
                    eq(RECIPIENTS), subjectCaptor.capture(), anyString(), any());
            assertThat(subjectCaptor.getValue()).isEqualTo("Seatech notification");
        }

        @Test
        void send_withNoAAndBerthNumber_producesFormattedSubjectWithBerthNumber() {
            // Provide a translation for the state
            when(messageSource.getMessage(eq("state.confirmed"), any(), any(Locale.class)))
                    .thenReturn("Confirmed");
            ArgumentCaptor<String> subjectCaptor = ArgumentCaptor.forClass(String.class);

            service.send(RECIPIENTS, notificationWithNoa(NoaState.CONFIRMED, "2025/42"), LOCALE);

            verify(emailService).sendFromTemplateAsync(
                    eq(RECIPIENTS), subjectCaptor.capture(), anyString(), any());
            assertThat(subjectCaptor.getValue()).isEqualTo("NoA 2025/42: Confirmed");
        }

        @Test
        void send_withNoAButNoBerthNumber_producesSimpleNoaSubject() {
            // No translation → state falls back to NoaState.toString() = "CONFIRMED"
            ArgumentCaptor<String> subjectCaptor = ArgumentCaptor.forClass(String.class);

            service.send(RECIPIENTS, notificationWithNoa(NoaState.CONFIRMED, null), LOCALE);

            verify(emailService).sendFromTemplateAsync(
                    eq(RECIPIENTS), subjectCaptor.capture(), anyString(), any());
            assertThat(subjectCaptor.getValue()).isEqualTo("NoA: CONFIRMED");
        }

        @Test
        void sendCreditsWarning_subjectContainsPortName() {
            ArgumentCaptor<String> subjectCaptor = ArgumentCaptor.forClass(String.class);

            service.sendCreditsWarning(RECIPIENTS, "neverland-port", "400,100", "15", "2026-03-26T08:00");

            verify(emailService).sendFromTemplateAsync(
                    eq(RECIPIENTS), subjectCaptor.capture(), anyString(), any());
            assertThat(subjectCaptor.getValue()).contains("neverland-port");
        }
    }
}

