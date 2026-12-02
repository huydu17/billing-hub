package vn.java.b2bsystem.service;

import org.springframework.data.domain.Page;
import vn.java.b2bsystem.entity.SystemAuditLog;
import vn.java.b2bsystem.entity.User;

import java.util.List;

public interface AuditLogService {
    Page<SystemAuditLog> getAuditLogs(int page, int size);
    List<SystemAuditLog> getAuditLogsByEntity(String entityName, String entityId);
    void logAction(String entityName, String entityId, String action, String oldValue, String newValue, User user);
}