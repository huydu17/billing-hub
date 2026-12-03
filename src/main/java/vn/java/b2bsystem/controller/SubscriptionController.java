package vn.java.b2bsystem.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import vn.java.b2bsystem.dto.request.SubscriptionCreateRequest;
import vn.java.b2bsystem.dto.response.HttpResponse;
import vn.java.b2bsystem.dto.response.SubscriptionResponse;
import vn.java.b2bsystem.dtomapper.SubscriptionDTOMapper;
import vn.java.b2bsystem.entity.Subscription;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.SubscriptionStatus;
import vn.java.b2bsystem.service.SubscriptionService;

import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;

import static java.time.LocalDateTime.now;
import static java.util.Map.of;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.OK;

@RestController
@RequestMapping("/api/v1/subscriptions")
@RequiredArgsConstructor
@Tag(name = "5. Subscriptions", description = "Quản lý hợp đồng & gói cước định kỳ B2B")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE') or hasAuthority('CREATE:SUBSCRIPTION')")
    public ResponseEntity<HttpResponse> createSubscription(
            @RequestBody @Valid SubscriptionCreateRequest form,
            Authentication authentication) {
        User authenticatedUser = (User) authentication.getPrincipal();
        Subscription subscription = subscriptionService.createSubscription(form, authenticatedUser);
        return ResponseEntity.created(URI.create("/api/v1/subscriptions/" + subscription.getId()))
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("subscription", SubscriptionDTOMapper.fromSubscription(subscription)))
                        .message("Tạo gói đăng ký dịch vụ thành công")
                        .status(CREATED)
                        .statusCode(CREATED.value())
                        .build());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT')")
    public ResponseEntity<HttpResponse> getSubscriptions(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "status", required = false) SubscriptionStatus status) {
        Page<SubscriptionResponse> subscriptionsPage = subscriptionService.getSubscriptions(page, size, status)
                .map(SubscriptionDTOMapper::fromSubscription);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("page", subscriptionsPage))
                        .message("Lấy danh sách gói đăng ký thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT')")
    public ResponseEntity<HttpResponse> getSubscription(@PathVariable("id") Long id) {
        Subscription subscription = subscriptionService.getSubscriptionById(id);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("subscription", SubscriptionDTOMapper.fromSubscription(subscription)))
                        .message("Lấy thông tin gói đăng ký thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT')")
    public ResponseEntity<HttpResponse> getSubscriptionsByCustomer(@PathVariable("customerId") Long customerId) {
        List<SubscriptionResponse> subscriptions = subscriptionService.getSubscriptionsByCustomer(customerId).stream()
                .map(SubscriptionDTOMapper::fromSubscription)
                .collect(Collectors.toList());
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("subscriptions", subscriptions))
                        .message("Lấy danh sách gói đăng ký của khách hàng thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE')")
    public ResponseEntity<HttpResponse> cancelSubscription(
            @PathVariable("id") Long id,
            Authentication authentication) {
        User authenticatedUser = (User) authentication.getPrincipal();
        Subscription subscription = subscriptionService.cancelSubscription(id, authenticatedUser);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("subscription", SubscriptionDTOMapper.fromSubscription(subscription)))
                        .message("Hủy gói đăng ký dịch vụ thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }
}
