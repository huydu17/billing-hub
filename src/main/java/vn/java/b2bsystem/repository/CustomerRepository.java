package vn.java.b2bsystem.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.enumeration.CustomerStatus;

import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByEmail(String email);
    Optional<Customer> findByEmailAndIsDeletedFalse(String email);
    boolean existsByEmailAndIsDeletedFalse(String email);
    Page<Customer> findByIsDeletedFalse(Pageable pageable);
    Page<Customer> findByNameContainingIgnoreCaseAndIsDeletedFalse(String name, Pageable pageable);
    long countByIsDeletedFalse();
    long countByIsDeletedFalseAndStatus(CustomerStatus status);
}
