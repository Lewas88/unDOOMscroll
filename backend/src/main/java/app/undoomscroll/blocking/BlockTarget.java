package app.undoomscroll.blocking;

import java.util.Locale;
import java.util.Objects;

/** Something that can be blocked: a service known to the DNS provider (for example TikTok) or a domain. */
public sealed interface BlockTarget {

    /** A service from the provider's catalogue, identified by the provider's id, such as {@code tiktok}. */
    record Service(String id) implements BlockTarget {
        public Service {
            Objects.requireNonNull(id, "id");
        }
    }

    /** A domain and its subdomains, such as {@code example.com}. */
    record Domain(String name) implements BlockTarget {
        public Domain {
            name = Objects.requireNonNull(name, "name").trim().toLowerCase(Locale.ROOT);
        }
    }
}
