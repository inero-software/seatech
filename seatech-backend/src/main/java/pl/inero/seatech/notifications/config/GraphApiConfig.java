package pl.inero.seatech.notifications.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.azure.identity.ClientSecretCredential;
import com.azure.identity.ClientSecretCredentialBuilder;
import com.microsoft.graph.authentication.TokenCredentialAuthProvider;
import com.microsoft.graph.requests.GraphServiceClient;

import okhttp3.Request;

@Configuration
public class GraphApiConfig {

    @Value("${graphapi.email.notification.tenant-id}")
    private String tenantId;

    @Value("${graphapi.email.notification.client-id}")
    private String clientId;

    @Value("${graphapi.email.notification.client-secret}")
    private String clientSecret;

    private GraphServiceClient<Request> initializeGraphForAppOnlyAuth() {
        ClientSecretCredential clientSecretCredential = new ClientSecretCredentialBuilder().clientId(clientId)
                .tenantId(tenantId)
                .clientSecret(clientSecret)
                .build();

        final TokenCredentialAuthProvider authProvider = new TokenCredentialAuthProvider(
                List.of("https://graph.microsoft.com/.default"), clientSecretCredential);

        return GraphServiceClient.builder().authenticationProvider(authProvider).buildClient();
    }

    @Bean
    @ConditionalOnProperty(name = "graphapi.email.notification.enabled", havingValue = "true")
    public GraphServiceClient<Request> mailClient() {
        return initializeGraphForAppOnlyAuth();
    }
}
