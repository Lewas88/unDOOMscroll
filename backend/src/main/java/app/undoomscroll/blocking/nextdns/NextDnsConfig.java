package app.undoomscroll.blocking.nextdns;

import app.undoomscroll.blocking.DnsBlockerPort;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(NextDnsProperties.class)
public class NextDnsConfig {

    @Bean
    DnsBlockerPort dnsBlocker(NextDnsProperties properties) {
        return new NextDnsClient(RestClient.builder(), properties);
    }
}
