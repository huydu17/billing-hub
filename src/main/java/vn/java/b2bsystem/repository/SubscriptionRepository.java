package vn.java.b2bsystem.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.java.b2bsystem.entity.Subscription;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
    Collection<Subscription> findByCustomerId(Long customerId);
    List<Subscription> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Page<Subscription> findByStatus(SubscriptionStatus status, Pageable pageable);
    List<Subscription> findByStatusAndNextBillDateLessThanEqual(SubscriptionStatus status, LocalDate date);
    long countByCustomerIdAndStatus(Long customerId, SubscriptionStatus status);
    long countByStatus(SubscriptionStatus status);
}
