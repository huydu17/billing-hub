package vn.java.b2bsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.java.b2bsystem.entity.AccountVerification;
import vn.java.b2bsystem.entity.User;

import java.util.Optional;

@Repository
public interface AccountVerificationRepository extends JpaRepository<AccountVerification, Long> {
    Optional<AccountVerification> findByUrl(String url);
    Optional<AccountVerification> findByUser(User user);

    @Modifying
    @Query("DELETE FROM AccountVerification a WHERE a.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
