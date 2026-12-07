package app.undoomscroll.connection;

import app.undoomscroll.blocking.DnsBlockerPort;
import app.undoomscroll.blocking.DnsProfile;
import app.undoomscroll.crypto.SecretCipher;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Connects users to their NextDNS profile and gives the rest of the app the decrypted credentials. */
@Service
public class DnsConnectionService {

    private final DnsConnectionRepository connections;
    private final DnsBlockerPort dnsBlocker;
    private final SecretCipher cipher;
    private final Clock clock;

    public DnsConnectionService(
            DnsConnectionRepository connections, DnsBlockerPort dnsBlocker, SecretCipher cipher, Clock clock) {
        this.connections = connections;
        this.dnsBlocker = dnsBlocker;
        this.cipher = cipher;
        this.clock = clock;
    }

    /**
     * Checks the credentials against NextDNS and saves them, replacing any previous connection.
     *
     * @throws app.undoomscroll.blocking.DnsBlockerException if NextDNS rejects them or cannot be reached; nothing is saved
     */
    @Transactional
    public DnsConnection connect(UUID userId, String profileId, String apiKey) {
        String cleanProfileId = profileId.trim();
        String cleanApiKey = apiKey.trim();
        dnsBlocker.verify(new DnsProfile(cleanProfileId, cleanApiKey));

        String encrypted = cipher.encrypt(cleanApiKey, userId.toString());
        DnsConnection connection = connections
                .findById(userId)
                .map(existing -> {
                    existing.update(cleanProfileId, encrypted, clock.instant());
                    return existing;
                })
                .orElseGet(() -> new DnsConnection(userId, cleanProfileId, encrypted, clock.instant()));
        return connections.save(connection);
    }

    @Transactional(readOnly = true)
    public Optional<DnsConnection> find(UUID userId) {
        return connections.findById(userId);
    }

    @Transactional
    public void disconnect(UUID userId) {
        connections.deleteById(userId);
    }

    /** The user's decrypted credentials, for calling {@link DnsBlockerPort}. */
    @Transactional(readOnly = true)
    public Optional<DnsProfile> profileOf(UUID userId) {
        return connections
                .findById(userId)
                .map(connection -> new DnsProfile(
                        connection.getProfileId(), cipher.decrypt(connection.getEncryptedApiKey(), userId.toString())));
    }
}
