package zk.repository;

import zk.entity.Nullifier;   // ✅ THIS LINE IS CRITICAL
import org.springframework.data.jpa.repository.JpaRepository;

public interface NullifierRepo extends JpaRepository<Nullifier, Long> {
    boolean existsByNullifierHash(String hash);
}