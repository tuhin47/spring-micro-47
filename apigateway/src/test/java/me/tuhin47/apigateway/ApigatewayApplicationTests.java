package me.tuhin47.apigateway;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.Map;

//@SpringBootTest
class ApigatewayApplicationTests {

	@Test
	void oauthClientIssuerIncludesRealmWhenConfigServerDefinesBaseIssuer() throws IOException {
		var applicationConfig = new YamlPropertySourceLoader().load("application", new ClassPathResource("application.yml")).getFirst();
		var environment = new StandardEnvironment();
		environment.getPropertySources().addFirst(new MapPropertySource("test", Map.of(
			"DOMAIN_SCHEME", "http",
			"DOMAIN_NAME", "gateway",
			"DOMAIN_PORT", "8888",
			"KC_HTTP_RELATIVE_PATH", "sso"
		)));
		environment.getPropertySources().addLast(new MapPropertySource("config-server", Map.of("issuer", "http://gateway:8888/sso")));
		environment.getPropertySources().addLast(applicationConfig);

		var issuerUri = environment.resolveRequiredPlaceholders("${spring.security.oauth2.client.provider.tuhin47.issuer-uri}");

		Assertions.assertEquals("http://gateway:8888/sso/realms/tuhin47", issuerUri);
	}

}
