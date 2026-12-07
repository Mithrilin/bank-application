package com.example.front.client;

import com.example.front.dto.CashAction;
import com.example.front.dto.CashResponse;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureStubRunner(
        ids = "com.example:cash-service:+:stubs:18083",
        stubsMode = StubRunnerProperties.StubsMode.LOCAL
)
@TestPropertySource(properties = "gateway.base.url=http://localhost:18083")
class CashGatewayClientTest {

    @Autowired
    private GatewayClient gatewayClient;

    @MockitoBean
    private OAuth2AuthorizedClientManager authorizedClientManager;

    @BeforeEach
    void stubOAuth2() {
        ClientRegistration registration = ClientRegistration
                .withRegistrationId("keycloak")
                .clientId("front-client")
                .clientSecret("front-secret")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost/login/oauth2/code/keycloak")
                .authorizationUri("http://localhost/dummy/auth")
                .tokenUri("http://localhost/dummy/token")
                .build();

        OAuth2AccessToken token = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER, "test-token",
                Instant.now(), Instant.now().plusSeconds(3600));

        when(authorizedClientManager.authorize(any()))
                .thenReturn(new OAuth2AuthorizedClient(registration, "ivanov", token));
    }

    @Test
    void cashProcess_put_shouldReturnResponse() {
        CashResponse response = gatewayClient.cashProcess(CashAction.PUT, 100);

        assertThat(response.action()).isEqualTo(CashAction.PUT);
        assertThat(response.login()).isEqualTo("ivanov");
    }

    @Test
    void cashProcess_get_shouldReturnResponse() {
        CashResponse response = gatewayClient.cashProcess(CashAction.GET, 100);

        assertThat(response.action()).isEqualTo(CashAction.GET);
        assertThat(response.login()).isEqualTo("ivanov");
    }
}