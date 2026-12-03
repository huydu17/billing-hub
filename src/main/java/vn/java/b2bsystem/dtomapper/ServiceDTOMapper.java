package vn.java.b2bsystem.dtomapper;

import vn.java.b2bsystem.dto.response.ServicePriceHistoryResponse;
import vn.java.b2bsystem.dto.response.ServiceResponse;
import vn.java.b2bsystem.entity.Service;
import vn.java.b2bsystem.entity.ServicePriceHistory;

public class ServiceDTOMapper {

    public static ServiceResponse fromService(Service service) {
        if (service == null) return null;
        return ServiceResponse.builder()
                .id(service.getId())
                .name(service.getName())
                .description(service.getDescription())
                .price(service.getPrice())
                .taxRate(service.getTaxRate())
                .isActive(service.isActive())
                .createdAt(service.getCreatedAt())
                .updatedAt(service.getUpdatedAt())
                .build();
    }

    public static ServicePriceHistoryResponse fromPriceHistory(ServicePriceHistory history) {
        if (history == null) return null;
        return ServicePriceHistoryResponse.builder()
                .id(history.getId())
                .serviceId(history.getService() != null ? history.getService().getId() : null)
                .oldPrice(history.getOldPrice())
                .newPrice(history.getNewPrice())
                .oldTaxRate(history.getOldTaxRate())
                .newTaxRate(history.getNewTaxRate())
                .changedAt(history.getChangedAt())
                .changedBy(UserSummaryDTOMapper.fromUser(history.getChangedBy()))
                .build();
    }
}
