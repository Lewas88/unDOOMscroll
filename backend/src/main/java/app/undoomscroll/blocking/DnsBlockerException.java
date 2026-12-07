package app.undoomscroll.blocking;

/** A request to the DNS provider failed. Messages never contain the API key. */
public class DnsBlockerException extends RuntimeException {

    public DnsBlockerException(String message) {
        super(message);
    }

    public DnsBlockerException(String message, Throwable cause) {
        super(message, cause);
    }

    /** The API key is missing, wrong or cannot access the profile. */
    public static class InvalidCredentials extends DnsBlockerException {
        public InvalidCredentials() {
            super("The DNS provider rejected the API key");
        }
    }

    /** The profile does not exist, or the API key cannot see it. */
    public static class ProfileNotFound extends DnsBlockerException {
        public ProfileNotFound(String profileId) {
            super("The DNS provider has no profile " + profileId);
        }
    }

    /** Too many requests: retry later. */
    public static class RateLimited extends DnsBlockerException {
        public RateLimited() {
            super("The DNS provider is rate limiting requests");
        }
    }

    /** The provider failed, timed out or could not be reached. */
    public static class Unavailable extends DnsBlockerException {
        public Unavailable(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /** The provider refused the change, for example because a list is full. */
    public static class Rejected extends DnsBlockerException {
        public Rejected(String message) {
            super(message);
        }
    }
}
