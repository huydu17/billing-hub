package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.java.b2bsystem.entity.Event;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.entity.UserEvent;
import vn.java.b2bsystem.enumeration.EventType;
import vn.java.b2bsystem.repository.EventRepository;
import vn.java.b2bsystem.repository.UserEventRepository;
import vn.java.b2bsystem.repository.UserRepository;
import vn.java.b2bsystem.service.UserEventService;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class UserEventServiceImpl implements UserEventService {

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final UserEventRepository userEventRepository;

    @Override
    @Async
    public void logEvent(String email, EventType type, String device, String ipAddress) {
        try {
            Optional<User> userOptional = userRepository.findByEmail(email.trim().toLowerCase());
            if (userOptional.isEmpty()) {
                log.debug("Không thể ghi log sự kiện: Không tìm thấy người dùng với email {}", email);
                return;
            }

            User user = userOptional.get();

            Event event = eventRepository.findByType(type.name())
                    .orElseGet(() -> {
                        Event newEvent = Event.builder()
                                .type(type.name())
                                .description(type.getDescription())
                                .build();
                        return eventRepository.save(newEvent);
                    });

            UserEvent userEvent = UserEvent.builder()
                    .user(user)
                    .event(event)
                    .device(device)
                    .ipAddress(ipAddress)
                    .build();

            userEventRepository.save(userEvent);
            log.info("Đã ghi log sự kiện [{}] cho người dùng {} từ IP: {}", type.name(), email, ipAddress);
        } catch (Exception exception) {
            log.warn("Không thể lưu UserEvent: {}", exception.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserEvent> getUserEvents(Long userId) {
        if (userId == null) return Collections.emptyList();
        return userEventRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }
}
