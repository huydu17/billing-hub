package vn.java.b2bsystem.service;

import org.springframework.data.domain.Page;
import vn.java.b2bsystem.entity.Service;
import vn.java.b2bsystem.entity.ServicePriceHistory;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.dto.request.ServiceCreateRequest;
import vn.java.b2bsystem.dto.request.ServiceUpdateRequest;

import java.util.List;

public interface CatalogService {
    Service createService(ServiceCreateRequest form);
    Service updateService(Long id, ServiceUpdateRequest form, User authenticatedUser);
    Service getServiceById(Long id);
    Page<Service> getServices(int page, int size, String search, Boolean activeOnly);
    List<ServicePriceHistory> getPriceHistory(Long serviceId);
}