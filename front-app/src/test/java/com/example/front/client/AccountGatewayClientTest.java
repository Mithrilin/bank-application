package com.example.front.client;

import com.example.front.dto.AccountDto;
import com.example.front.dto.ShortAccountDto;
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
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureStubRunner(
        ids = "com.example:account-service:+:stubs:18082",
        stubsMode = StubRunnerProperties.StubsMode.LOCAL
)
@TestPropertySource(properties = "gateway.base.url=http://localhost:18082")
class AccountGatewayClientTest {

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
    void getAccount_shouldReturnAccountFromStub() {
        AccountDto account = gatewayClient.getAccount();

        assertThat(account.login()).isEqualTo("ivanov");
        assertThat(account.balance()).isEqualTo(100);
        assertThat(account.birthdate()).isEqualTo(LocalDate.of(2001, 1, 1));
    }

    @Test
    void getOtherAccounts_shouldReturnListFromStub() {
        List<ShortAccountDto> others = gatewayClient.getOtherAccounts();

        assertThat(others).hasSize(2);
        assertThat(others).extracting(ShortAccountDto::login)
                .containsExactlyInAnyOrder("petrov", "sidorov");
    }

    @Test
    void editAccount_shouldReturnUpdatedAccount() {
        AccountDto account = gatewayClient.editAccount("Иванов Иван Иванович",
                LocalDate.of(2001, 1, 1));

        assertThat(account.name()).isEqualTo("Иванов Иван Иванович");
    }
}