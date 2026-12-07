package app.undoomscroll.connection;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A user's NextDNS profile. The API key is only ever held encrypted here. */
@Entity
@Table(name = "dns_connections")
public class DnsConnection {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "profile_id", nullable = false)
    private String profileId;

    @Column(name = "encrypted_api_key", nullable = false)
    private String encryptedApiKey;

    @Column(name = "connected_at", nullable = false)
    private Instant connectedAt;

    protected DnsConnection() {}

    public DnsConnection(UUID userId, String profileId, String encryptedApiKey, Instant connectedAt) {
        this.userId = userId;
        update(profileId, encryptedApiKey, connectedAt);
    }

    void update(String profileId, String encryptedApiKey, Instant connectedAt) {
        this.profileId = profileId;
        this.encryptedApiKey = encryptedApiKey;
        this.connectedAt = connectedAt;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getProfileId() {
        return profileId;
    }

    public String getEncryptedApiKey() {
        return encryptedApiKey;
    }

    public Instant getConnectedAt() {
        return connectedAt;
    }
}
