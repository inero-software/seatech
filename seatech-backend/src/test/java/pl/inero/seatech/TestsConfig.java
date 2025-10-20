package pl.inero.seatech;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.reactive.function.client.ServletOAuth2AuthorizedClientExchangeFilterFunction;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.reactive.function.client.WebClient;
import pl.inero.commons.auth.boundary.AuthContext;
import pl.inero.seatech.auth.entity.Roles;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static pl.inero.seatech.auth.config.WebClientsConfig.KEYCLOAK_WEB_CLIENT;
import static pl.inero.seatech.auth.entity.Attributes.COMPANY_ATTRIBUTE_KEY;

@TestConfiguration
public class TestsConfig {

    @MockBean
    ClientRegistrationRepository clientRegistrationRepository;

    @MockBean
    OAuth2AuthorizedClientRepository oAuth2AuthorizedClientRepository;

    @MockBean
    OAuth2AuthorizedClientService oAuth2AuthorizedClientService;

    @MockBean
    JwtDecoder jwtDecoder;

    @Bean
    @Primary
    public AuthorizedClientServiceOAuth2AuthorizedClientManager testAuthorizedClientManager(ClientRegistrationRepository clientRegistrationRepository,
                                                                                            OAuth2AuthorizedClientService authorizedClientService) {
        var authorizedClientManager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                clientRegistrationRepository, authorizedClientService);
        authorizedClientManager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .build());

        return authorizedClientManager;
    }

    @Bean
    @Primary
    @Qualifier(KEYCLOAK_WEB_CLIENT)
    public WebClient mockWebClient(@Qualifier("testAuthorizedClientManager") AuthorizedClientServiceOAuth2AuthorizedClientManager authorizedClientManager) {
        var oauth2Client = new ServletOAuth2AuthorizedClientExchangeFilterFunction(authorizedClientManager);
        oauth2Client.setDefaultClientRegistrationId("keycloak");

        final var uriSpecMock = mock(WebClient.RequestHeadersUriSpec.class);
        final var requestHeadersSpec = mock(WebClient.RequestHeadersSpec.class);
        final var responseSpec = mock(WebClient.ResponseSpec.class);

        when(uriSpecMock.uri(anyString(), any(Object[].class))).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(any(ParameterizedTypeReference.class))).thenReturn(Mono.just(Collections.emptyList()));

        WebClient mockWebClient = mock(WebClient.class);
        when(mockWebClient.get()).thenReturn(uriSpecMock);
        when(mockWebClient.mutate()).thenReturn(WebClient.builder().apply(oauth2Client.oauth2Configuration()));

        return mockWebClient;
    }

    @Bean
    @Primary
    public AuthContext mockAuthContext() {
        AuthContext mockAuthContext = mock(AuthContext.class);
        String subject = UUID.randomUUID().toString();
        when(mockAuthContext.getSubject()).thenReturn(subject);
        when(mockAuthContext.getJwtClaim(COMPANY_ATTRIBUTE_KEY)).thenReturn(1L);
        when(mockAuthContext.isUserInAnyRole(Roles.ROLE_SHIP_ADMIN, Roles.ROLE_SHIPPING_AGENT)).thenReturn(true);
        return mockAuthContext;
    }
}
