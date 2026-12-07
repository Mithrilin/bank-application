package com.example.transfer.contract;

import com.example.transfer.client.AccountClient;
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
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureStubRunner(
        ids = "com.example:account-service:+:stubs:18082",
        stubsMode = StubRunnerProperties.StubsMode.LOCAL
)
@TestPropertySource(properties = "account-service.url=http://localhost:18082")
@ActiveProfiles("test")
class AccountClientConsumerTest {

    @Autowired
    private AccountClient accountClient;

    @MockitoBean
    private OAuth2AuthorizedClientManager authorizedClientManager;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void stubOAuth2() {
        ClientRegistration registration = ClientRegistration
                .withRegistrationId("keycloak")
                .clientId("transfer-service")
                .clientSecret("transfer-secret")
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                .tokenUri("http://localhost/dummy")
                .build();

        OAuth2AccessToken token = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER, "test-token",
                Instant.now(), Instant.now().plusSeconds(3600));

        when(authorizedClientManager.authorize(any()))
                .thenReturn(new OAuth2AuthorizedClient(registration, "transfer-service", token));
    }

    @Test
    void debit_shouldMatchAccountServiceContract() throws Exception {
        assertThatCode(() -> accountClient.debit("petrov", 100))
                .doesNotThrowAnyException();

        assertThat(lastRequest())
                .contains("\"method\" : \"POST\"")
                .contains("\"url\" : \"/accounts/petrov/debit\"");
    }

    @Test
    void credit_shouldMatchAccountServiceContract() throws Exception {
        assertThatCode(() -> accountClient.credit("petrov", 150))
                .doesNotThrowAnyException();

        assertThat(lastRequest())
                .contains("\"method\" : \"POST\"")
                .contains("\"url\" : \"/accounts/petrov/credit\"");
    }

    private String lastRequest() throws Exception {
        HttpClient http = HttpClient.newHttpClient();
        HttpResponse<String> response = http.send(
                HttpRequest.newBuilder()
                        .uri(URI.create("http://localhost:18082/__admin/requests"))
                        .GET().build(),
                HttpResponse.BodyHandlers.ofString());
        return response.body();
    }
}