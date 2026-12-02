package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.java.b2bsystem.entity.SystemAuditLog;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.repository.SystemAuditLogRepository;
import vn.java.b2bsystem.service.AuditLogService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AuditLogServiceImpl implements AuditLogService {

    private final SystemAuditLogRepository auditLogRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<SystemAuditLog> getAuditLogs(int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size);
        return auditLogRepository.findAllByOrderByChangedAtDesc(pageRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SystemAuditLog> getAuditLogsByEntity(String entityName, String entityId) {
        return auditLogRepository.findByEntityNameAndEntityIdOrderByChangedAtDesc(entityName, entityId);
    }

    @Override
    public void logAction(String entityName, String entityId, String action, String oldValue, String newValue, User user) {
        SystemAuditLog auditLog = SystemAuditLog.builder()
                .entityName(entityName)
                .entityId(entityId)
                .action(action)
                .oldValue(oldValue)
                .newValue(newValue)
                .changedBy(user)
                .build();
        auditLogRepository.save(auditLog);
    }
}