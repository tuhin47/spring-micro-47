package me.tuhin47.auth.security.oauth2.user;

import me.tuhin47.auth.exception.OAuth2AuthenticationProcessingException;
import me.tuhin47.auth.security.oauth2.SocialProvider;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeycloakOAuth2UserInfoTest {

	@Test
	void reportsProviderForEachSupportedRegistrationId() {
		for (SocialProvider provider : new SocialProvider[] {
			SocialProvider.GOOGLE,
			SocialProvider.FACEBOOK,
			SocialProvider.GITHUB,
			SocialProvider.LINKEDIN,
			SocialProvider.TWITTER,
			SocialProvider.KEYCLOAK
		}) {
			OAuth2UserInfo userInfo = OAuth2UserInfoFactory.getOAuth2UserInfo(provider.getProviderType(), Map.of());

			assertEquals(provider, userInfo.getProvider());
		}
	}

	@Test
	void mapsStandardOidcClaims() {
		OAuth2UserInfo userInfo = OAuth2UserInfoFactory.getOAuth2UserInfo("keycloak", Map.of(
			"sub", "keycloak-user-id",
			"name", "Keycloak User",
			"email", "user@example.com",
			"picture", "https://example.com/avatar.png"
		));

		assertEquals("keycloak-user-id", userInfo.getId());
		assertEquals("Keycloak User", userInfo.getName());
		assertEquals("user@example.com", userInfo.getEmail());
		assertEquals("https://example.com/avatar.png", userInfo.getImageUrl());
	}

	@Test
	void supportsRegistrationIdCaseInsensitivelyAndOptionalPicture() {
		OAuth2UserInfo userInfo = OAuth2UserInfoFactory.getOAuth2UserInfo("Keycloak", Map.of(
			"sub", "keycloak-user-id",
			"name", "Keycloak User",
			"email", "user@example.com"
		));

		assertNull(userInfo.getImageUrl());
	}

	@Test
	void rejectsUnsupportedProvider() {
		OAuth2AuthenticationProcessingException exception = assertThrows(
			OAuth2AuthenticationProcessingException.class,
			() -> OAuth2UserInfoFactory.getOAuth2UserInfo("unsupported", Map.of())
		);

		assertTrue(exception.getMessage().contains("unsupported"));
	}
}