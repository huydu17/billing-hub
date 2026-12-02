package vn.java.b2bsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.java.b2bsystem.entity.UserRole;

import java.util.Collection;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, Long> {
    Collection<UserRole> findByUserId(Long userId);
}
