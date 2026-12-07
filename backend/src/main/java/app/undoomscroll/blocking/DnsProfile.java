package app.undoomscroll.blocking;

import java.util.Objects;

/** Credentials for one profile at the DNS provider. The API key is never included in {@link #toString()}. */
public record DnsProfile(String profileId, String apiKey) {

    public DnsProfile {
        Objects.requireNonNull(profileId, "profileId");
        Objects.requireNonNull(apiKey, "apiKey");
    }

    @Override
    public String toString() {
        return "DnsProfile[profileId=" + profileId + ", apiKey=***]";
    }
}
