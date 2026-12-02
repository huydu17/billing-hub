package vn.java.b2bsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.java.b2bsystem.entity.ResetPasswordVerification;

import java.util.Optional;

@Repository
public interface ResetPasswordVerificationRepository extends JpaRepository<ResetPasswordVerification, Long> {
    Optional<ResetPasswordVerification> findByUrl(String url);

    @Modifying
    @Query("DELETE FROM ResetPasswordVerification r WHERE r.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
