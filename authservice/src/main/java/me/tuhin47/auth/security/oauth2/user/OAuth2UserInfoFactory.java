package me.tuhin47.auth.security.oauth2.user;

import me.tuhin47.auth.exception.OAuth2AuthenticationProcessingException;
import me.tuhin47.auth.security.oauth2.SocialProvider;

import java.util.Map;

public class OAuth2UserInfoFactory {
	public static OAuth2UserInfo getOAuth2UserInfo(String provider, Map<String, Object> attributes) {
		if (provider.equalsIgnoreCase(SocialProvider.GOOGLE.getProviderType())) {
			return new GoogleOAuth2UserInfo(attributes);
		} else if (provider.equalsIgnoreCase(SocialProvider.FACEBOOK.getProviderType())) {
			return new FacebookOAuth2UserInfo(attributes);
		} else if (provider.equalsIgnoreCase(SocialProvider.GITHUB.getProviderType())) {
			return new GithubOAuth2UserInfo(attributes);
		} else if (provider.equalsIgnoreCase(SocialProvider.LINKEDIN.getProviderType())) {
			return new LinkedinOAuth2UserInfo(attributes);
		} else if (provider.equalsIgnoreCase(SocialProvider.TWITTER.getProviderType())) {
			return new TwitterOAuth2UserInfo(attributes);
		} else if (provider.equalsIgnoreCase(SocialProvider.KEYCLOAK.getProviderType())) {
			return new KeycloakOAuth2UserInfo(attributes);
		} else {
			throw new OAuth2AuthenticationProcessingException("Sorry! Login with " + provider + " is not supported yet.");
		}
	}
}
