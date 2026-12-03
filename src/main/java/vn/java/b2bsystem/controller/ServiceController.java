package vn.java.b2bsystem.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import vn.java.b2bsystem.dto.request.ServiceCreateRequest;
import vn.java.b2bsystem.dto.request.ServiceUpdateRequest;
import vn.java.b2bsystem.dto.response.HttpResponse;
import vn.java.b2bsystem.dto.response.ServicePriceHistoryResponse;
import vn.java.b2bsystem.dto.response.ServiceResponse;
import vn.java.b2bsystem.dtomapper.ServiceDTOMapper;
import vn.java.b2bsystem.entity.Service;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.service.CatalogService;

import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;

import static java.time.LocalDateTime.now;
import static java.util.Map.of;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.OK;

@Tag(name = "Service Catalog", description = "Quản lý danh mục gói cước, dịch vụ B2B & lịch sử giá")
@RestController
@RequestMapping("/api/v1/services")
@RequiredArgsConstructor
public class ServiceController {

    private final CatalogService catalogService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER')")
    public ResponseEntity<HttpResponse> createService(@RequestBody @Valid ServiceCreateRequest form) {
        Service service = catalogService.createService(form);
        return ResponseEntity.created(URI.create("/api/v1/services/" + service.getId()))
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("service", ServiceDTOMapper.fromService(service)))
                        .message("Tạo dịch vụ mới thành công")
                        .status(CREATED)
                        .statusCode(CREATED.value())
                        .build());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT') or hasAuthority('READ:SERVICE')")
    public ResponseEntity<HttpResponse> getServices(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "activeOnly", required = false) Boolean activeOnly) {
        Page<ServiceResponse> servicesPage = catalogService.getServices(page, size, search, activeOnly)
                .map(ServiceDTOMapper::fromService);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("page", servicesPage))
                        .message("Lấy danh sách dịch vụ thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT') or hasAuthority('READ:SERVICE')")
    public ResponseEntity<HttpResponse> getService(@PathVariable("id") Long id) {
        Service service = catalogService.getServiceById(id);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("service", ServiceDTOMapper.fromService(service)))
                        .message("Lấy thông tin dịch vụ thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER')")
    public ResponseEntity<HttpResponse> updateService(
            @PathVariable("id") Long id,
            @RequestBody @Valid ServiceUpdateRequest form,
            Authentication authentication) {
        User authenticatedUser = (User) authentication.getPrincipal();
        Service updatedService = catalogService.updateService(id, form, authenticatedUser);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("service", ServiceDTOMapper.fromService(updatedService)))
                        .message("Cập nhật thông tin dịch vụ thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/{id}/price-history")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT') or hasAuthority('READ:SERVICE')")
    public ResponseEntity<HttpResponse> getPriceHistory(@PathVariable("id") Long id) {
        List<ServicePriceHistoryResponse> priceHistory = catalogService.getPriceHistory(id).stream()
                .map(ServiceDTOMapper::fromPriceHistory)
                .collect(Collectors.toList());
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("priceHistory", priceHistory))
                        .message("Lấy lịch sử giá dịch vụ thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }
}
