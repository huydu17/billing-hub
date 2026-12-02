package vn.java.b2bsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.java.b2bsystem.entity.TwoFactorVerification;
import vn.java.b2bsystem.entity.User;

import java.util.Optional;

@Repository
public interface TwoFactorVerificationRepository extends JpaRepository<TwoFactorVerification, Long> {
    Optional<TwoFactorVerification> findByUserAndCode(User user, String code);

    @Modifying
    @Query("DELETE FROM TwoFactorVerification t WHERE t.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
