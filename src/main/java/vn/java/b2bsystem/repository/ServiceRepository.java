package vn.java.b2bsystem.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.java.b2bsystem.entity.Service;

import java.util.Optional;

@Repository
public interface ServiceRepository extends JpaRepository<Service, Long> {
    Optional<Service> findByName(String name);
    boolean existsByName(String name);
    Page<Service> findByIsActiveTrue(Pageable pageable);
    Page<Service> findByNameContainingIgnoreCase(String name, Pageable pageable);
}