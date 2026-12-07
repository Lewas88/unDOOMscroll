package app.undoomscroll.blocking.nextdns;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.noContent;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.patchRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.status;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.undoomscroll.blocking.BlockTarget.Domain;
import app.undoomscroll.blocking.BlockTarget.Service;
import app.undoomscroll.blocking.DnsBlockerException;
import app.undoomscroll.blocking.DnsProfile;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.web.client.RestClient;

class NextDnsClientTests {

    private static final String KEY = "test-api-key-123";
    private static final DnsProfile PROFILE = new DnsProfile("abc123", KEY);
    private static final String SERVICES = "/profiles/abc123/parentalControl/services";
    private static final String DENYLIST = "/profiles/abc123/denylist";

    @RegisterExtension
    static WireMockExtension nextDns = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private NextDnsClient client;

    @BeforeEach
    void createClient() {
        NextDnsProperties properties =
                new NextDnsProperties(URI.create(nextDns.baseUrl()), Duration.ofSeconds(1), Duration.ofMillis(500));
        client = new NextDnsClient(RestClient.builder(), properties);
    }

    @Nested
    class Verify {

        @Test
        void succeedsWhenTheProfileIsReachableWithTheKey() {
            nextDns.stubFor(get("/profiles/abc123")
                    .withHeader("X-Api-Key", equalTo(KEY))
                    .willReturn(okJson("""
                            {"data": {"id": "abc123", "name": "Home"}}
                            """)));

            assertThatCode(() -> client.verify(PROFILE)).doesNotThrowAnyException();
        }

        @Test
        void reportsAWrongKey() {
            nextDns.stubFor(get("/profiles/abc123").willReturn(status(403).withBody("""
                    {"errors": [{"code": "authRequired"}]}
                    """)));

            assertThatThrownBy(() -> client.verify(PROFILE)).isInstanceOf(DnsBlockerException.InvalidCredentials.class);
        }

        @Test
        void reportsAnUnknownProfile() {
            nextDns.stubFor(get("/profiles/abc123").willReturn(status(404)));

            assertThatThrownBy(() -> client.verify(PROFILE))
                    .isInstanceOf(DnsBlockerException.ProfileNotFound.class)
                    .hasMessageContaining("abc123");
        }
    }

    @Nested
    class Block {

        @Test
        void addsAServiceToParentalControl() {
            nextDns.stubFor(post(SERVICES).willReturn(noContent()));

            client.block(PROFILE, new Service("tiktok"));

            nextDns.verify(postRequestedFor(urlEqualTo(SERVICES))
                    .withHeader("X-Api-Key", equalTo(KEY))
                    .withRequestBody(equalToJson("""
                            {"id": "tiktok", "active": true}
                            """)));
        }

        @Test
        void addsADomainToTheDenylist() {
            nextDns.stubFor(post(DENYLIST).willReturn(noContent()));

            client.block(PROFILE, new Domain("Example.COM "));

            nextDns.verify(postRequestedFor(urlEqualTo(DENYLIST)).withRequestBody(equalToJson("""
                    {"id": "example.com", "active": true}
                    """)));
        }

        @Test
        void activatesAServiceThatIsAlreadyInTheList() {
            nextDns.stubFor(post(SERVICES).willReturn(okJson("""
                    {"errors": [{"code": "duplicate"}]}
                    """)));
            nextDns.stubFor(patch(urlEqualTo(SERVICES + "/tiktok")).willReturn(noContent()));

            client.block(PROFILE, new Service("tiktok"));

            nextDns.verify(patchRequestedFor(urlEqualTo(SERVICES + "/tiktok")).withRequestBody(equalToJson("""
                    {"active": true, "recreation": false}
                    """)));
        }

        @Test
        void activatesADomainThatIsAlreadyInTheList() {
            nextDns.stubFor(post(DENYLIST).willReturn(okJson("""
                    {"errors": [{"code": "duplicate"}]}
                    """)));
            nextDns.stubFor(patch(urlEqualTo(DENYLIST + "/example.com")).willReturn(noContent()));

            client.block(PROFILE, new Domain("example.com"));

            nextDns.verify(
                    patchRequestedFor(urlEqualTo(DENYLIST + "/example.com")).withRequestBody(equalToJson("""
                            {"active": true}
                            """)));
        }

        @Test
        void reportsChangesThatNextDnsRefuses() {
            nextDns.stubFor(post(DENYLIST).willReturn(status(400).withBody("""
                    {"errors": [{"code": "listLimitExceeded", "list": "denylist", "limit": 5000}]}
                    """)));

            assertThatThrownBy(() -> client.block(PROFILE, new Domain("example.com")))
                    .isInstanceOf(DnsBlockerException.Rejected.class);
        }
    }

    @Nested
    class Unblock {

        @Test
        void removesAService() {
            nextDns.stubFor(delete(SERVICES + "/tiktok").willReturn(noContent()));

            client.unblock(PROFILE, new Service("tiktok"));

            nextDns.verify(deleteRequestedFor(urlEqualTo(SERVICES + "/tiktok")).withHeader("X-Api-Key", equalTo(KEY)));
        }

        @Test
        void removesADomain() {
            nextDns.stubFor(delete(DENYLIST + "/example.com").willReturn(noContent()));

            client.unblock(PROFILE, new Domain("example.com"));

            nextDns.verify(deleteRequestedFor(urlEqualTo(DENYLIST + "/example.com")));
        }

        @Test
        void succeedsWhenTheTargetIsNotBlocked() {
            nextDns.stubFor(delete(SERVICES + "/tiktok").willReturn(status(404)));

            assertThatCode(() -> client.unblock(PROFILE, new Service("tiktok"))).doesNotThrowAnyException();
        }
    }

    @Nested
    class ListBlocked {

        @Test
        void returnsActiveServicesAndDomains() {
            nextDns.stubFor(get(SERVICES).willReturn(okJson("""
                    {"data": [
                      {"id": "tiktok", "active": true, "recreation": false},
                      {"id": "instagram", "active": false, "recreation": false}
                    ]}
                    """)));
            nextDns.stubFor(get(DENYLIST).willReturn(okJson("""
                    {"data": [
                      {"id": "example.com", "active": true},
                      {"id": "news.example", "active": false}
                    ]}
                    """)));

            assertThat(client.listBlocked(PROFILE)).containsExactly(new Service("tiktok"), new Domain("example.com"));
        }

        @Test
        void returnsNothingForEmptyLists() {
            nextDns.stubFor(get(SERVICES).willReturn(okJson("{\"data\": []}")));
            nextDns.stubFor(get(DENYLIST).willReturn(okJson("{\"data\": []}")));

            assertThat(client.listBlocked(PROFILE)).isEmpty();
        }
    }

    @Nested
    class Failures {

        @Test
        void rateLimiting() {
            nextDns.stubFor(get(SERVICES).willReturn(status(429).withBody("""
                    {"errors": [{"code": "rateLimit"}]}
                    """)));

            assertThatThrownBy(() -> client.listBlocked(PROFILE)).isInstanceOf(DnsBlockerException.RateLimited.class);
        }

        @Test
        void serverErrors() {
            nextDns.stubFor(post(SERVICES).willReturn(status(504)));

            assertThatThrownBy(() -> client.block(PROFILE, new Service("tiktok")))
                    .isInstanceOf(DnsBlockerException.Unavailable.class);
        }

        @Test
        void slowResponsesTimeOut() {
            nextDns.stubFor(get("/profiles/abc123").willReturn(okJson("{}").withFixedDelay(2_000)));

            assertThatThrownBy(() -> client.verify(PROFILE)).isInstanceOf(DnsBlockerException.Unavailable.class);
        }

        @Test
        void connectionErrors() {
            nextDns.stubFor(get("/profiles/abc123")
                    .willReturn(aResponse()
                            .withFault(com.github.tomakehurst.wiremock.http.Fault.CONNECTION_RESET_BY_PEER)));

            assertThatThrownBy(() -> client.verify(PROFILE)).isInstanceOf(DnsBlockerException.Unavailable.class);
        }

        @Test
        void neverLeakTheApiKey() {
            nextDns.stubFor(get("/profiles/abc123").willReturn(status(403)));

            assertThatThrownBy(() -> client.verify(PROFILE))
                    .satisfies(error -> assertThat(error.getMessage()).doesNotContain(KEY));
            assertThat(PROFILE.toString()).doesNotContain(KEY);
        }
    }
}
