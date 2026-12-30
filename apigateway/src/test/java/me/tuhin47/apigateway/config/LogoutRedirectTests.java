package me.tuhin47.apigateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryReactiveClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.web.server.WebFilterExchange;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LogoutRedirectTests {

    private static final String CLIENT_ID = "tuhin47-confidential";
    private static final String REGISTRATION_ID = "keycloak";

    @Test
    void discoveredEndSessionEndpointUsesConfiguredPostLogoutRedirectUri() {
        assertPostLogoutRedirectUri(
            "https://frontend.example/home",
            Map.<String, Object>of("end_session_endpoint", "https://keycloak.example/logout"));
    }

    @Test
    void fallbackEndSessionEndpointUsesConfiguredPostLogoutRedirectUri() {
        assertPostLogoutRedirectUri("https://frontend.example/home", Map.of());
    }

    private void assertPostLogoutRedirectUri(String configuredDestination, Map<String, Object> providerMetadata) {
        ClientRegistration registration = ClientRegistration.withRegistrationId(REGISTRATION_ID)
            .clientId(CLIENT_ID)
            .clientSecret("secret")
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
            .authorizationUri("https://keycloak.example/authorize")
            .tokenUri("https://keycloak.example/token")
            .userInfoUri("https://keycloak.example/userinfo")
            .userNameAttributeName("sub")
            .jwkSetUri("https://keycloak.example/certs")
            .clientName("Keycloak")
            .providerConfigurationMetadata(providerMetadata)
            .build();
        var clientRegistrations = new InMemoryReactiveClientRegistrationRepository(registration);

        WebSecurityConfig.LogoutProperties properties = new WebSecurityConfig.LogoutProperties();
        properties.setPostLogoutRedirectUri(configuredDestination);
        WebSecurityConfig.LogoutProperties.ProviderLogoutProperties providerProperties =
            new WebSecurityConfig.LogoutProperties.ProviderLogoutProperties();
        providerProperties.setLogoutUri(URI.create("https://keycloak.example/logout"));
        providerProperties.setPostLogoutUriParameterName("post_logout_redirect_uri");
        properties.setRegistration(Map.of(REGISTRATION_ID, providerProperties));

        var handler = new WebSecurityConfig.DelegatingOidcClientInitiatedServerLogoutSuccessHandler(
            clientRegistrations, properties, properties.getPostLogoutRedirectUri());
        var idToken = new OidcIdToken("id-token", Instant.now(), Instant.now().plusSeconds(300), Map.of("sub", "user"));
        var principal = new DefaultOidcUser(List.of(new SimpleGrantedAuthority("ROLE_USER")), idToken);
        var authentication = new OAuth2AuthenticationToken(principal, principal.getAuthorities(), REGISTRATION_ID);
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/logout").build());

        StepVerifier.create(handler.onLogoutSuccess(new WebFilterExchange(exchange, ignored -> Mono.empty()), authentication))
            .verifyComplete();

        URI location = exchange.getResponse().getHeaders().getLocation();
        assertEquals(configuredDestination, UriComponentsBuilder.fromUri(location).build().getQueryParams()
            .getFirst("post_logout_redirect_uri"));
    }
}