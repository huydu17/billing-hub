package vn.java.b2bsystem.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import vn.java.b2bsystem.dto.response.CustomerActivityResponse;
import vn.java.b2bsystem.dto.response.CustomerResponse;
import vn.java.b2bsystem.dto.response.HttpResponse;
import vn.java.b2bsystem.dtomapper.CustomerDTOMapper;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.CustomerActivity;
import vn.java.b2bsystem.dto.request.CustomerActivityRequest;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.CustomerStatus;
import vn.java.b2bsystem.dto.request.CustomerCreateRequest;
import vn.java.b2bsystem.dto.request.CustomerUpdateRequest;
import vn.java.b2bsystem.service.CustomerService;

import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;

import static java.time.LocalDateTime.now;
import static java.util.Map.of;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.OK;

@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
@Tag(name = "2. Customers & CRM", description = "Quản lý khách hàng doanh nghiệp & cá nhân, Nhật ký tương tác CRM")
public class CustomerController {

    private final CustomerService customerService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE') or hasAuthority('CREATE:CUSTOMER')")
    public ResponseEntity<HttpResponse> createCustomer(@RequestBody @Valid CustomerCreateRequest form, Authentication authentication) {
        User authenticatedUser = (User) authentication.getPrincipal();
        Customer customer = customerService.createCustomer(form, authenticatedUser);
        return ResponseEntity.created(URI.create("/api/v1/customers/" + customer.getId()))
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("customer", CustomerDTOMapper.fromCustomer(customer)))
                        .message("Tạo khách hàng mới thành công")
                        .status(CREATED)
                        .statusCode(CREATED.value())
                        .build());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT') or hasAuthority('READ:CUSTOMER')")
    public ResponseEntity<HttpResponse> getCustomers(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "search", required = false) String search) {
        Page<CustomerResponse> customersPage = customerService.getCustomers(page, size, search)
                .map(CustomerDTOMapper::fromCustomer);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("page", customersPage))
                        .message("Lấy danh sách khách hàng thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT') or hasAuthority('READ:CUSTOMER')")
    public ResponseEntity<HttpResponse> getCustomer(@PathVariable("id") Long id) {
        Customer customer = customerService.getCustomerById(id);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("customer", CustomerDTOMapper.fromCustomer(customer)))
                        .message("Lấy thông tin khách hàng thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE') or hasAuthority('UPDATE:CUSTOMER')")
    public ResponseEntity<HttpResponse> updateCustomer(
            @PathVariable("id") Long id,
            @RequestBody @Valid CustomerUpdateRequest form,
            Authentication authentication) {
        User authenticatedUser = (User) authentication.getPrincipal();
        Customer updatedCustomer = customerService.updateCustomer(id, form, authenticatedUser);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("customer", CustomerDTOMapper.fromCustomer(updatedCustomer)))
                        .message("Cập nhật thông tin khách hàng thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE') or hasAuthority('UPDATE:CUSTOMER')")
    public ResponseEntity<HttpResponse> updateCustomerStatus(
            @PathVariable("id") Long id,
            @RequestParam("status") CustomerStatus status,
            Authentication authentication) {
        User authenticatedUser = (User) authentication.getPrincipal();
        Customer updatedCustomer = customerService.updateCustomerStatus(id, status, authenticatedUser);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("customer", CustomerDTOMapper.fromCustomer(updatedCustomer)))
                        .message("Cập nhật trạng thái khách hàng thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','ACCOUNTANT') or hasAuthority('DELETE:CUSTOMER')")
    public ResponseEntity<HttpResponse> deleteCustomer(@PathVariable("id") Long id, Authentication authentication) {
        User authenticatedUser = (User) authentication.getPrincipal();
        customerService.deleteCustomer(id, authenticatedUser);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .message("Xóa khách hàng thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/{id}/activities")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT') or hasAuthority('READ:CUSTOMER')")
    public ResponseEntity<HttpResponse> getCustomerActivities(@PathVariable("id") Long id) {
        List<CustomerActivityResponse> activities = customerService.getCustomerActivities(id).stream()
                .map(CustomerDTOMapper::fromActivity)
                .collect(Collectors.toList());
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("activities", activities))
                        .message("Lấy nhật ký hoạt động của khách hàng thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/activities/all")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE','ACCOUNTANT') or hasAuthority('READ:CUSTOMER')")
    public ResponseEntity<HttpResponse> getAllCustomerActivities(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        Page<CustomerActivityResponse> activities = customerService.getAllCustomerActivities(page, size)
                .map(CustomerDTOMapper::fromActivity);
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("page", activities))
                        .message("Lấy danh sách nhật ký tương tác thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @PostMapping("/{id}/activities")
    @PreAuthorize("hasAnyRole('ADMIN','SYSADMIN','MANAGER','SALE') or hasAuthority('CREATE:CUSTOMER')")
    public ResponseEntity<HttpResponse> createCustomerActivity(
            @PathVariable("id") Long id,
            @RequestBody @Valid CustomerActivityRequest request,
            Authentication authentication) {
        User authenticatedUser = (User) authentication.getPrincipal();
        CustomerActivity activity = customerService.createCustomerActivity(id, request.getAction(), request.getNotes(), authenticatedUser);
        return ResponseEntity.created(URI.create("/api/v1/customers/" + id + "/activities/" + activity.getId()))
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("activity", CustomerDTOMapper.fromActivity(activity)))
                        .message("Ghi nhận tương tác thành công")
                        .status(CREATED)
                        .statusCode(CREATED.value())
                        .build());
    }
}
