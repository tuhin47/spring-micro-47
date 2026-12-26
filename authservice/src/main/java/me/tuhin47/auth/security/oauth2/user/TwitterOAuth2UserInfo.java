package me.tuhin47.auth.security.oauth2.user;

import me.tuhin47.auth.security.oauth2.SocialProvider;

import java.util.Map;

public class TwitterOAuth2UserInfo extends GithubOAuth2UserInfo {

	public TwitterOAuth2UserInfo(Map<String, Object> attributes) {
		super(attributes);
	}

	@Override
	public SocialProvider getProvider() {
		return SocialProvider.TWITTER;
	}
}