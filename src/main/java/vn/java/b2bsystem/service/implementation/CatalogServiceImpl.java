package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.java.b2bsystem.entity.ServicePriceHistory;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.dto.request.ServiceCreateRequest;
import vn.java.b2bsystem.dto.request.ServiceUpdateRequest;
import vn.java.b2bsystem.repository.ServicePriceHistoryRepository;
import vn.java.b2bsystem.repository.ServiceRepository;
import vn.java.b2bsystem.service.CatalogService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class CatalogServiceImpl implements CatalogService {

    private final ServiceRepository serviceRepository;
    private final ServicePriceHistoryRepository servicePriceHistoryRepository;

    @Override
    public vn.java.b2bsystem.entity.Service createService(ServiceCreateRequest form) {
        if (serviceRepository.existsByName(form.getName())) {
            throw new ApiException("Dịch vụ với tên '" + form.getName() + "' đã tồn tại.");
        }

        boolean active = form.getIsActive() != null ? form.getIsActive() : true;

        vn.java.b2bsystem.entity.Service service = vn.java.b2bsystem.entity.Service.builder()
                .name(form.getName())
                .description(form.getDescription())
                .price(form.getPrice())
                .taxRate(form.getTaxRate())
                .isActive(active)
                .build();

        return serviceRepository.save(service);
    }

    @Override
    public vn.java.b2bsystem.entity.Service updateService(Long id, ServiceUpdateRequest form, User authenticatedUser) {
        vn.java.b2bsystem.entity.Service service = getServiceById(id);

        if (!service.getName().equalsIgnoreCase(form.getName()) && serviceRepository.existsByName(form.getName())) {
            throw new ApiException("Tên dịch vụ '" + form.getName() + "' đã được sử dụng.");
        }

        boolean priceOrTaxChanged = service.getPrice().compareTo(form.getPrice()) != 0
                || service.getTaxRate().compareTo(form.getTaxRate()) != 0;

        if (priceOrTaxChanged) {
            ServicePriceHistory priceHistory = ServicePriceHistory.builder()
                    .service(service)
                    .oldPrice(service.getPrice())
                    .newPrice(form.getPrice())
                    .oldTaxRate(service.getTaxRate())
                    .newTaxRate(form.getTaxRate())
                    .changedBy(authenticatedUser)
                    .build();
            servicePriceHistoryRepository.save(priceHistory);
        }

        service.setName(form.getName());
        service.setDescription(form.getDescription());
        service.setPrice(form.getPrice());
        service.setTaxRate(form.getTaxRate());
        if (form.getIsActive() != null) {
            service.setActive(form.getIsActive());
        }

        return serviceRepository.save(service);
    }

    @Override
    @Transactional(readOnly = true)
    public vn.java.b2bsystem.entity.Service getServiceById(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new ApiException("Không tìm thấy dịch vụ với mã ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<vn.java.b2bsystem.entity.Service> getServices(int page, int size, String search, Boolean activeOnly) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("id").descending());
        if (Boolean.TRUE.equals(activeOnly)) {
            return serviceRepository.findByIsActiveTrue(pageRequest);
        }
        if (StringUtils.hasText(search)) {
            return serviceRepository.findByNameContainingIgnoreCase(search.trim(), pageRequest);
        }
        return serviceRepository.findAll(pageRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServicePriceHistory> getPriceHistory(Long serviceId) {
        getServiceById(serviceId);
        return servicePriceHistoryRepository.findByServiceIdOrderByChangedAtDesc(serviceId);
    }
}