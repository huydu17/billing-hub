package vn.java.b2bsystem.service;

import vn.java.b2bsystem.entity.UserEvent;
import vn.java.b2bsystem.enumeration.EventType;

import java.util.List;

public interface UserEventService {
    void logEvent(String email, EventType type, String device, String ipAddress);
    List<UserEvent> getUserEvents(Long userId);
}
