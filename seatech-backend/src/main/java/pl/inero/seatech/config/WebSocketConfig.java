package pl.inero.seatech.config;

import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.NativeMessageHeaderAccessor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.List;

@Configuration
@RequiredArgsConstructor
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    public static final String QUEUE_PREFIX = "/queue/";
    public static final String NOA_STATUS_UPDATES = QUEUE_PREFIX + "noa-status-update";
    private static final String TOKEN_HEADER = "token";

    private final JwtDecoder jwtDecoder;
    private final AppProperties appProperties;

    @Bean
    public ThreadPoolTaskScheduler taskScheduler() {
        return new ThreadPoolTaskScheduler();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker(QUEUE_PREFIX)
                .setTaskScheduler(taskScheduler());
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/socket")
                .setAllowedOrigins(appProperties.getFrontEndUrl())
                .withSockJS();
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(@NotNull Message<?> message, @NotNull MessageChannel channel) {
                StompHeaderAccessor accessor =
                        NativeMessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

                if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
                    authenticateConnect(accessor, message);
                }
                return message;
            }
        });
    }

    private void authenticateConnect(StompHeaderAccessor accessor, Message<?> message) {
        List<String> tokenHeader = accessor.getNativeHeader(TOKEN_HEADER);
        if (tokenHeader == null || tokenHeader.isEmpty()) {
            throw new MessagingException(message, "STOMP CONNECT rejected: missing '" + TOKEN_HEADER + "' header");
        }

        try {
            final Jwt jwt = jwtDecoder.decode(tokenHeader.getFirst());
            final Authentication authentication = new JwtAuthenticationToken(jwt);
            authentication.setAuthenticated(true);
            accessor.setUser(authentication);
        } catch (Exception e) {
            throw new MessagingException(message, "STOMP CONNECT rejected: invalid authentication token", e);
        }
    }
}
