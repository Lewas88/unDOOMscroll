package app.undoomscroll.blocking;

import java.util.Set;

/**
 * Blocks and unblocks targets at a DNS provider. The rest of the application only talks to this interface, so the
 * real provider can be replaced by a fake in tests and in demo mode.
 *
 * <p>Blocking and unblocking are idempotent: blocking something already blocked, or unblocking something that is
 * not blocked, succeeds without changes.
 *
 * @throws DnsBlockerException from every method when the provider rejects the request or cannot be reached
 */
public interface DnsBlockerPort {

    /** Checks that the profile exists and the API key can access it. */
    void verify(DnsProfile profile);

    void block(DnsProfile profile, BlockTarget target);

    void unblock(DnsProfile profile, BlockTarget target);

    /** The targets that are blocked right now. */
    Set<BlockTarget> listBlocked(DnsProfile profile);
}
