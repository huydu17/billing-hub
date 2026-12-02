package vn.java.b2bsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.java.b2bsystem.entity.RolePermission;

import java.util.Collection;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {
    Collection<RolePermission> findByRoleId(Long roleId);
    void deleteByRoleId(Long roleId);
}
