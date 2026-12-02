package vn.java.b2bsystem.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.java.b2bsystem.entity.SystemAuditLog;

import java.util.Collection;
import java.util.List;

@Repository
public interface SystemAuditLogRepository extends JpaRepository<SystemAuditLog, Long> {
    Collection<SystemAuditLog> findByEntityNameAndEntityId(String entityName, String entityId);
    List<SystemAuditLog> findByEntityNameAndEntityIdOrderByChangedAtDesc(String entityName, String entityId);
    Page<SystemAuditLog> findAllByOrderByChangedAtDesc(Pageable pageable);
}