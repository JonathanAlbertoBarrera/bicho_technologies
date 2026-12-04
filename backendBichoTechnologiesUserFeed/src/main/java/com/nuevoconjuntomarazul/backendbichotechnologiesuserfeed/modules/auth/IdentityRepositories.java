package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

interface AccountRepository extends JpaRepository<Account, UUID> {
    Slice<Account> findByEmailContainingIgnoreCase(String email, Pageable pageable);
    boolean existsByEmail(String email);
    Optional<Account> findByGoogleSubject(String subject);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.email = :email")
    Optional<Account> lockByEmail(@Param("email") String email);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id")
    Optional<Account> lockById(@Param("id") UUID id);
}
interface RoleRepository extends JpaRepository<Role, String> {}
interface PermissionRepository extends JpaRepository<Permission, String> {}
interface SessionRepository extends JpaRepository<AuthSession, UUID> {
    @Modifying
    @Query("update AuthSession s set s.refreshHash = :next where s.id = :id and s.refreshHash = :old and s.expiresAt > :now")
    int rotate(@Param("id") UUID id, @Param("old") String old, @Param("next") String next, @Param("now") OffsetDateTime now);
    @Modifying @Query("delete from AuthSession s where s.id = :id and s.refreshHash = :hash")
    int revoke(@Param("id") UUID id, @Param("hash") String hash);
    @Modifying @Query("delete from AuthSession s where s.accountId = :account")
    void revokeAll(@Param("account") UUID account);
    @Modifying @Query("delete from AuthSession s where s.expiresAt <= :now")
    void purge(@Param("now") OffsetDateTime now);
}
interface ResetRepository extends JpaRepository<PasswordReset, UUID> {
    Optional<PasswordReset> findByTokenHash(String hash);
    @Modifying @Query("delete from PasswordReset r where r.accountId = :id and r.tokenHash = :hash and r.expiresAt > :now")
    int consume(@Param("id") UUID id, @Param("hash") String hash, @Param("now") OffsetDateTime now);
    @Modifying @Query("delete from PasswordReset r where r.expiresAt <= :now")
    void purge(@Param("now") OffsetDateTime now);
}
