package com.example.front.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    @Bean
    public ClientRegistrationRepository clientRegistrationRepository(
            @Value("${app.keycloak.issuer}") String issuer,
            @Value("${app.keycloak.internal-realm-url}") String internalRealmUrl,
            @Value("${app.keycloak.client-id}") String clientId,
            @Value("${app.keycloak.client-secret}") String clientSecret,
            @Value("${app.keycloak.redirect-uri}") String redirectUri) {

        String publicProtocolUrl = issuer + "/protocol/openid-connect";
        String internalProtocolUrl = internalRealmUrl + "/protocol/openid-connect";

        ClientRegistration registration =
                ClientRegistration.withRegistrationId("keycloak")
                        .clientId(clientId)
                        .clientSecret(clientSecret)
                        .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                        .redirectUri(redirectUri)
                        .scope("openid", "profile", "email")
                        .issuerUri(issuer)
                        .authorizationUri(publicProtocolUrl + "/auth")
                        .tokenUri(internalProtocolUrl + "/token")
                        .jwkSetUri(internalProtocolUrl + "/certs")
                        .userInfoUri(internalProtocolUrl + "/userinfo")
                        .userNameAttributeName("preferred_username")
                        .clientName("Keycloak")
                        .build();

        return new InMemoryClientRegistrationRepository(registration);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable);
        return http.build();
    }
}