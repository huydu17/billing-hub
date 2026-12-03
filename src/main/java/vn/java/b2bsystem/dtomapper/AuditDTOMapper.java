package vn.java.b2bsystem.dtomapper;

import vn.java.b2bsystem.dto.response.AuditLogResponse;
import vn.java.b2bsystem.dto.response.UserEventResponse;
import vn.java.b2bsystem.entity.Event;
import vn.java.b2bsystem.entity.SystemAuditLog;
import vn.java.b2bsystem.entity.UserEvent;

public class AuditDTOMapper {

    public static AuditLogResponse fromAuditLog(SystemAuditLog auditLog) {
        if (auditLog == null) return null;
        return AuditLogResponse.builder()
                .id(auditLog.getId())
                .entityName(auditLog.getEntityName())
                .entityId(auditLog.getEntityId())
                .action(auditLog.getAction())
                .oldValue(auditLog.getOldValue())
                .newValue(auditLog.getNewValue())
                .changedBy(UserSummaryDTOMapper.fromUser(auditLog.getChangedBy()))
                .changedAt(auditLog.getChangedAt())
                .build();
    }

    public static UserEventResponse.EventSummary toEventSummary(Event event) {
        if (event == null) return null;
        return UserEventResponse.EventSummary.builder()
                .id(event.getId())
                .type(event.getType())
                .description(event.getDescription())
                .build();
    }

    public static UserEventResponse fromUserEvent(UserEvent userEvent) {
        if (userEvent == null) return null;
        return UserEventResponse.builder()
                .id(userEvent.getId())
                .user(UserSummaryDTOMapper.fromUser(userEvent.getUser()))
                .event(toEventSummary(userEvent.getEvent()))
                .device(userEvent.getDevice())
                .browser(userEvent.getBrowser())
                .ipAddress(userEvent.getIpAddress())
                .createdAt(userEvent.getCreatedAt())
                .build();
    }
}
