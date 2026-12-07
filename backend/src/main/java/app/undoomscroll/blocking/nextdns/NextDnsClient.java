package app.undoomscroll.blocking.nextdns;

import app.undoomscroll.blocking.BlockTarget;
import app.undoomscroll.blocking.BlockTarget.Domain;
import app.undoomscroll.blocking.BlockTarget.Service;
import app.undoomscroll.blocking.DnsBlockerException;
import app.undoomscroll.blocking.DnsBlockerPort;
import app.undoomscroll.blocking.DnsProfile;
import java.io.IOException;
import java.net.http.HttpClient;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClient.RequestHeadersSpec.ConvertibleClientHttpResponse;

/**
 * {@link DnsBlockerPort} backed by the NextDNS API. Services are managed through Parental Control and domains through
 * the denylist.
 *
 * @see <a href="https://docs.nextdns.io/">NextDNS API documentation</a>
 */
public class NextDnsClient implements DnsBlockerPort {

    private static final String API_KEY_HEADER = "X-Api-Key";
    private static final String SERVICES = "/profiles/{profile}/parentalControl/services";
    private static final String DENYLIST = "/profiles/{profile}/denylist";

    private final RestClient http;

    public NextDnsClient(RestClient.Builder builder, NextDnsProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        this.http = builder.baseUrl(properties.baseUrl().toString())
                .requestFactory(requestFactory)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    public void verify(DnsProfile profile) {
        send(profile, HttpMethod.GET, "/profiles/{profile}", null, Map.of(), Outcome.PROFILE_LOOKUP);
    }

    @Override
    public void block(DnsProfile profile, BlockTarget target) {
        String collection = collectionOf(target);
        List<ApiError> errors =
                send(profile, HttpMethod.POST, collection, Map.of("id", idOf(target), "active", true), Map.of(), null);
        if (errors.stream().anyMatch(error -> "duplicate".equals(error.code()))) {
            // Already in the list, maybe inactive: make sure it is active.
            Map<String, Object> body =
                    target instanceof Service ? Map.of("active", true, "recreation", false) : Map.of("active", true);
            send(profile, HttpMethod.PATCH, collection + "/{id}", body, Map.of("id", idOf(target)), null);
        } else if (!errors.isEmpty()) {
            throw rejected(errors);
        }
    }

    @Override
    public void unblock(DnsProfile profile, BlockTarget target) {
        send(
                profile,
                HttpMethod.DELETE,
                collectionOf(target) + "/{id}",
                null,
                Map.of("id", idOf(target)),
                Outcome.MISSING_IS_FINE);
    }

    @Override
    public Set<BlockTarget> listBlocked(DnsProfile profile) {
        Set<BlockTarget> blocked = new LinkedHashSet<>();
        activeIds(profile, SERVICES).forEach(id -> blocked.add(new Service(id)));
        activeIds(profile, DENYLIST).forEach(id -> blocked.add(new Domain(id)));
        return blocked;
    }

    private List<String> activeIds(DnsProfile profile, String collection) {
        ListResponse response = exchange(profile, HttpMethod.GET, collection, null, Map.of(), r -> {
            failOnError(r.getStatusCode(), profile, null);
            return r.bodyTo(ListResponse.class);
        });
        if (response == null || response.data() == null) {
            return List.of();
        }
        return response.data().stream()
                .filter(entry -> !Boolean.FALSE.equals(entry.active()))
                .map(Entry::id)
                .toList();
    }

    /** Sends a request and returns the errors of a 200 response that did not apply the change, if any. */
    private List<ApiError> send(
            DnsProfile profile,
            HttpMethod method,
            String path,
            Object body,
            Map<String, String> variables,
            Outcome outcome) {
        return exchange(profile, method, path, body, variables, response -> {
            HttpStatusCode status = response.getStatusCode();
            if (outcome == Outcome.MISSING_IS_FINE && status.value() == 404) {
                return List.of();
            }
            failOnError(status, profile, outcome);
            if (status.value() == 204) {
                return List.of();
            }
            ErrorsResponse errors = response.bodyTo(ErrorsResponse.class);
            return errors == null || errors.errors() == null ? List.of() : errors.errors();
        });
    }

    private <T> T exchange(
            DnsProfile profile,
            HttpMethod method,
            String path,
            Object body,
            Map<String, String> variables,
            ResponseHandler<T> handler) {
        Map<String, String> uriVariables = new HashMap<>(variables);
        uriVariables.put("profile", profile.profileId());
        RestClient.RequestBodySpec request =
                http.method(method).uri(path, uriVariables).header(API_KEY_HEADER, profile.apiKey());
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        try {
            return request.exchange((req, response) -> handler.handle(response));
        } catch (ResourceAccessException e) {
            throw new DnsBlockerException.Unavailable("Could not reach NextDNS: " + e.getMostSpecificCause(), e);
        }
    }

    private static void failOnError(HttpStatusCode status, DnsProfile profile, Outcome outcome) {
        if (status.is2xxSuccessful()) {
            return;
        }
        switch (status.value()) {
            case 401, 403 -> throw new DnsBlockerException.InvalidCredentials();
            case 404 -> {
                if (outcome == Outcome.PROFILE_LOOKUP) {
                    throw new DnsBlockerException.ProfileNotFound(profile.profileId());
                }
                throw new DnsBlockerException.Rejected("NextDNS could not find the requested resource");
            }
            case 429 -> throw new DnsBlockerException.RateLimited();
            default -> {
                if (status.is5xxServerError()) {
                    throw new DnsBlockerException.Unavailable("NextDNS answered " + status.value(), null);
                }
                throw new DnsBlockerException.Rejected("NextDNS rejected the request with status " + status.value());
            }
        }
    }

    private static DnsBlockerException rejected(List<ApiError> errors) {
        return new DnsBlockerException.Rejected("NextDNS did not apply the change: "
                + errors.stream().map(ApiError::code).toList());
    }

    private static String collectionOf(BlockTarget target) {
        return switch (target) {
            case Service service -> SERVICES;
            case Domain domain -> DENYLIST;
        };
    }

    private static String idOf(BlockTarget target) {
        return switch (target) {
            case Service service -> service.id();
            case Domain domain -> domain.name();
        };
    }

    @FunctionalInterface
    private interface ResponseHandler<T> {
        T handle(ConvertibleClientHttpResponse response) throws IOException;
    }

    private enum Outcome {
        PROFILE_LOOKUP,
        MISSING_IS_FINE
    }

    record ListResponse(List<Entry> data) {}

    record Entry(String id, Boolean active) {}

    record ErrorsResponse(List<ApiError> errors) {}

    record ApiError(String code, String detail) {}
}
