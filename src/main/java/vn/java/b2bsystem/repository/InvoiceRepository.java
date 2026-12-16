package vn.java.b2bsystem.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.enumeration.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    @Query("SELECT DISTINCT i FROM Invoice i " +
           "LEFT JOIN FETCH i.customer " +
           "LEFT JOIN FETCH i.items it " +
           "LEFT JOIN FETCH it.service " +
           "WHERE i.id = :id")
    Optional<Invoice> findByIdWithDetails(@Param("id") Long id);

    boolean existsBySubscriptionIdAndBillingPeriod(Long subscriptionId, String billingPeriod);

    boolean existsByCustomerIdAndStatus(Long customerId, InvoiceStatus status);

    Page<Invoice> findByStatus(InvoiceStatus status, Pageable pageable);

    Page<Invoice> findByCustomerId(Long customerId, Pageable pageable);

    List<Invoice> findByStatusAndDueDateLessThan(InvoiceStatus status, LocalDate date);

    @Query("SELECT i FROM Invoice i WHERE i.status IN (vn.java.b2bsystem.enumeration.InvoiceStatus.ISSUED, vn.java.b2bsystem.enumeration.InvoiceStatus.OVERDUE)")
    List<Invoice> findUnpaidInvoicesForDunning();

    @Query("SELECT i FROM Invoice i WHERE " +
           "(:status IS NULL OR i.status = :status) AND " +
           "(:search IS NULL OR LOWER(i.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(i.customer.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Invoice> searchInvoices(@Param("status") InvoiceStatus status,
                                 @Param("search") String search,
                                 Pageable pageable);

    long countByStatus(InvoiceStatus status);

    @Query("SELECT COUNT(i) FROM Invoice i WHERE i.status IN :statuses")
    long countByStatusIn(@Param("statuses") List<InvoiceStatus> statuses);

    @Query("SELECT COALESCE(SUM(i.totalAmount), 0) FROM Invoice i WHERE i.status = :status")
    BigDecimal sumTotalAmountByStatus(@Param("status") InvoiceStatus status);
}
