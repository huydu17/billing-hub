package vn.java.b2bsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.java.b2bsystem.entity.ServicePriceHistory;

import java.util.Collection;
import java.util.List;

@Repository
public interface ServicePriceHistoryRepository extends JpaRepository<ServicePriceHistory, Long> {
    Collection<ServicePriceHistory> findByServiceId(Long serviceId);
    List<ServicePriceHistory> findByServiceIdOrderByChangedAtDesc(Long serviceId);
}