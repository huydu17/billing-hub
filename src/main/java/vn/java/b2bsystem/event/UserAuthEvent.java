package vn.java.b2bsystem.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;
import vn.java.b2bsystem.enumeration.EventType;

@Getter
public class UserAuthEvent extends ApplicationEvent {
    private final String email;
    private final EventType type;
    private final String device;
    private final String ipAddress;

    public UserAuthEvent(String email, EventType type, String device, String ipAddress) {
        super(email);
        this.email = email;
        this.type = type;
        this.device = device;
        this.ipAddress = ipAddress;
    }
}
