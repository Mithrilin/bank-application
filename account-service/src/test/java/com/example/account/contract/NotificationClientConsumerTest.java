package com.example.account.contract;

import com.example.account.client.NotificationClient;
import com.example.account.dto.NotificationRequest;
import com.example.account.dto.NotificationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.contract.stubrunner.spring.AutoConfigureStubRunner;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerProperties;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@AutoConfigureStubRunner(
        ids = "com.example:notification-service:+:stubs:18085",
        stubsMode = StubRunnerProperties.StubsMode.LOCAL
)
@TestPropertySource(properties = "notification-service.url=http://localhost:18085")
@ActiveProfiles("test")
class NotificationClientConsumerTest {

    @Autowired
    private NotificationClient notificationClient;

    @MockitoBean
    private OAuth2AuthorizedClientManager authorizedClientManager;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void stubOAuth2() {
        ClientRegistration registration = ClientRegistration
                .withRegistrationId("keycloak")
                .clientId("account-service")
                .clientSecret("account-secret")
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                .tokenUri("http://localhost/dummy")
                .build();

        OAuth2AccessToken accessToken = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER,
                "test-token",
                Instant.now(),
                Instant.now().plusSeconds(3600));

        OAuth2AuthorizedClient authorizedClient = new OAuth2AuthorizedClient(
                registration, "account-service", accessToken);

        when(authorizedClientManager.authorize(any())).thenReturn(authorizedClient);
    }

    @Test
    void send_shouldHitWireMockWithCorrectRequest() throws Exception {
        NotificationRequest request = new NotificationRequest(
                NotificationType.CASH_DEPOSIT,
                "ivanov",
                "Account credited with 500 rubles"
        );

        notificationClient.send(request);

        HttpClient http = HttpClient.newHttpClient();
        HttpRequest adminRequest = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:18085/__admin/requests"))
                .GET()
                .build();
        HttpResponse<String> adminResponse = http.send(adminRequest,
                HttpResponse.BodyHandlers.ofString());

        assertThat(adminResponse.statusCode()).isEqualTo(200);
        assertThat(adminResponse.body())
                .contains("\"method\" : \"POST\"")
                .contains("\"url\" : \"/notifications\"")
                .contains("CASH_DEPOSIT")
                .contains("ivanov");
    }
}