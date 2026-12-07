package app.undoomscroll.auth;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings for the tokens the API issues.
 *
 * @param secret base64-encoded HMAC key of at least 256 bits
 * @param ttl how long a token is valid
 */
@ConfigurationProperties(prefix = "undoomscroll.jwt")
public record JwtProperties(String secret, Duration ttl) {

    public JwtProperties {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("undoomscroll.jwt.secret (JWT_SECRET) must be set");
        }
        if (ttl == null) {
            ttl = Duration.ofHours(1);
        }
    }
}
