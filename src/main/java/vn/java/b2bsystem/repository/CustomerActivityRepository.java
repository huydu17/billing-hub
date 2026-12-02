package vn.java.b2bsystem.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.java.b2bsystem.entity.CustomerActivity;

import java.util.Collection;
import java.util.List;

@Repository
public interface CustomerActivityRepository extends JpaRepository<CustomerActivity, Long> {
    Collection<CustomerActivity> findByCustomerId(Long customerId);
    List<CustomerActivity> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Page<CustomerActivity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
