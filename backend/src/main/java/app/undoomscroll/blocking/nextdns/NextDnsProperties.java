package app.undoomscroll.blocking.nextdns;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Connection settings for the NextDNS API.
 *
 * @param baseUrl the API root, overridable for tests
 * @param connectTimeout how long to wait to open a connection
 * @param readTimeout how long to wait for a response
 */
@ConfigurationProperties(prefix = "undoomscroll.nextdns")
public record NextDnsProperties(URI baseUrl, Duration connectTimeout, Duration readTimeout) {

    public NextDnsProperties {
        if (baseUrl == null) {
            baseUrl = URI.create("https://api.nextdns.io");
        }
        if (connectTimeout == null) {
            connectTimeout = Duration.ofSeconds(3);
        }
        if (readTimeout == null) {
            readTimeout = Duration.ofSeconds(10);
        }
    }
}
