package vn.java.b2bsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.java.b2bsystem.entity.InvoiceItem;

import java.util.Collection;

@Repository
public interface InvoiceItemRepository extends JpaRepository<InvoiceItem, Long> {
    Collection<InvoiceItem> findByInvoiceId(Long invoiceId);
}
