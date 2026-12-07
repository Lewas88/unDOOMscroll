package app.unscroll.connection;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DnsConnectionRepository extends JpaRepository<DnsConnection, UUID> {}
