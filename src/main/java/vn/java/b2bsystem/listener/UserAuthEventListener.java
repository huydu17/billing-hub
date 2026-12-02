package vn.java.b2bsystem.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import vn.java.b2bsystem.event.UserAuthEvent;
import vn.java.b2bsystem.service.UserEventService;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserAuthEventListener {

    private final UserEventService userEventService;

    @EventListener
    @Async
    public void onUserAuthEvent(UserAuthEvent event) {
        userEventService.logEvent(event.getEmail(), event.getType(), event.getDevice(), event.getIpAddress());
    }
}
