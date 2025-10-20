package pl.inero.seatech.auth.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.reactive.function.client.ServletOAuth2AuthorizedClientExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import pl.inero.seatech.vesselfinderapi.config.VesselfinderApiConfig;

@Configuration
public class WebClientsConfig {
    public static final String VESSELFINDER_WEB_CLIENT = "vesselfinderWebClient";
    public static final String KEYCLOAK_WEB_CLIENT = "keycloakWebClient";

    @Bean
    @Qualifier(VESSELFINDER_WEB_CLIENT)
    public WebClient vesselfinderWebClient(VesselfinderApiConfig vesselfinderApiConfig) {
        return WebClient.builder()
                .baseUrl(vesselfinderApiConfig.getBaseUrl())
                .build();
    }

    @Bean
    public AuthorizedClientServiceOAuth2AuthorizedClientManager authorizedClientManager(ClientRegistrationRepository clientRegistrationRepository,
                                                                                        OAuth2AuthorizedClientService authorizedClientService) {
        var authorizedClientManager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                clientRegistrationRepository, authorizedClientService);
        authorizedClientManager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .build());

        return authorizedClientManager;
    }

    @Bean
    @Qualifier(KEYCLOAK_WEB_CLIENT)
    WebClient webClient(AuthorizedClientServiceOAuth2AuthorizedClientManager authorizedClientManager) {
        var oauth2Client = new ServletOAuth2AuthorizedClientExchangeFilterFunction(authorizedClientManager);
        oauth2Client.setDefaultClientRegistrationId("keycloak");

        return WebClient.builder()
                .apply(oauth2Client.oauth2Configuration())
                .build();
    }
}

