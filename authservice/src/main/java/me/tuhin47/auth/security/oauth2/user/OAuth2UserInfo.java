package me.tuhin47.auth.security.oauth2.user;

import lombok.Getter;
import me.tuhin47.auth.security.oauth2.SocialProvider;

import java.util.Map;

@Getter
public abstract class OAuth2UserInfo {
	protected Map<String, Object> attributes;

	public OAuth2UserInfo(Map<String, Object> attributes) {
		this.attributes = attributes;
	}

    public abstract String getId();

	public abstract String getName();

	public abstract String getEmail();

	public abstract String getImageUrl();

    public abstract SocialProvider getProvider();
}
