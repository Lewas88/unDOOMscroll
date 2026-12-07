package app.undoomscroll.connection;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in user's NextDNS connection. Responses never include the API key. */
@RestController
@RequestMapping("/api/nextdns/connection")
public class DnsConnectionController {

    private final DnsConnectionService service;

    public DnsConnectionController(DnsConnectionService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ConnectionResponse> get(@AuthenticationPrincipal Jwt jwt) {
        return service.find(userId(jwt))
                .map(ConnectionResponse::of)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping
    public ConnectionResponse connect(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ConnectRequest request) {
        return ConnectionResponse.of(service.connect(userId(jwt), request.profileId(), request.apiKey()));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disconnect(@AuthenticationPrincipal Jwt jwt) {
        service.disconnect(userId(jwt));
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    public record ConnectRequest(
            @NotBlank(message = "Profile ID is required")
            @Pattern(regexp = "\\s*[a-zA-Z0-9]{1,32}\\s*", message = "Enter the ID shown in your NextDNS profile")
            String profileId,

            @NotBlank(message = "API key is required") @Size(max = 200, message = "This API key is too long")
            String apiKey) {}

    public record ConnectionResponse(String profileId, Instant connectedAt) {
        static ConnectionResponse of(DnsConnection connection) {
            return new ConnectionResponse(connection.getProfileId(), connection.getConnectedAt());
        }
    }
}
