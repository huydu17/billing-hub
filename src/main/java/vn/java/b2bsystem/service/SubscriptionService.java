package vn.java.b2bsystem.service;

import org.springframework.data.domain.Page;
import vn.java.b2bsystem.entity.Subscription;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;
import vn.java.b2bsystem.dto.request.SubscriptionCreateRequest;

import java.util.List;

public interface SubscriptionService {
    Subscription createSubscription(SubscriptionCreateRequest form, User authenticatedUser);
    Subscription getSubscriptionById(Long id);
    Page<Subscription> getSubscriptions(int page, int size, SubscriptionStatus status);
    List<Subscription> getSubscriptionsByCustomer(Long customerId);
    Subscription cancelSubscription(Long id, User authenticatedUser);
}