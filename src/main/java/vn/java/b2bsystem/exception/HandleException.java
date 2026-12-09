package vn.java.b2bsystem.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import vn.java.b2bsystem.dto.response.ResponseError;

import java.util.List;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.*;

@RestControllerAdvice
@Slf4j
public class HandleException extends ResponseEntityExceptionHandler {

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        log.error("Internal exception: {}", exception.getMessage());
        String path = extractPath(request);
        HttpStatus status = HttpStatus.valueOf(statusCode.value());
        ResponseError errorResponse = new ResponseError(status.value(), status.getReasonPhrase(), exception.getMessage(), path);
        return new ResponseEntity<>(errorResponse, statusCode);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        log.error("Validation error: {}", exception.getMessage());
        List<FieldError> fieldErrors = exception.getBindingResult().getFieldErrors();
        String fieldMessage = fieldErrors.stream().map(FieldError::getDefaultMessage).collect(Collectors.joining(", "));
        String path = extractPath(request);
        HttpStatus status = HttpStatus.valueOf(statusCode.value());
        ResponseError errorResponse = new ResponseError(status.value(), status.getReasonPhrase(), fieldMessage, path);
        return new ResponseEntity<>(errorResponse, statusCode);
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ResponseError> apiException(ApiException exception, HttpServletRequest request) {
        log.error("API error: {}", exception.getMessage());
        return createErrorResponse(BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ResponseError> badCredentialsException(BadCredentialsException exception, HttpServletRequest request) {
        log.error("Bad credentials: {}", exception.getMessage());
        return createErrorResponse(BAD_REQUEST, "Email hoặc mật khẩu không chính xác.", request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ResponseError> accessDeniedException(AccessDeniedException exception, HttpServletRequest request) {
        log.error("Access denied: {}", exception.getMessage());
        return createErrorResponse(FORBIDDEN, "Truy cập bị từ chối. Bạn không có quyền thực hiện thao tác này.", request);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ResponseError> disabledException(DisabledException exception, HttpServletRequest request) {
        log.error("Account disabled: {}", exception.getMessage());
        return createErrorResponse(BAD_REQUEST, "Tài khoản người dùng hiện đang bị vô hiệu hóa.", request);
    }

    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ResponseError> lockedException(LockedException exception, HttpServletRequest request) {
        log.error("Account locked: {}", exception.getMessage());
        return createErrorResponse(BAD_REQUEST, "Tài khoản người dùng hiện đang bị khóa.", request);
    }

    @ExceptionHandler(RateLimitException.class)
    public ResponseEntity<ResponseError> rateLimitException(RateLimitException exception, HttpServletRequest request) {
        log.warn("Rate limit exceeded: {}", exception.getMessage());
        return createErrorResponse(TOO_MANY_REQUESTS, exception.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ResponseError> dataIntegrityViolationException(DataIntegrityViolationException exception, HttpServletRequest request) {
        log.error("Data integrity violation: {}", exception.getMessage());
        String path = request.getRequestURI();
        if (path.contains("/users")) {
            return createErrorResponse(CONFLICT, "Không thể xóa nhân viên này vì tài khoản đã có dữ liệu ràng buộc liên quan (khách hàng, hóa đơn, thuê bao...). Bạn nên dùng tính năng Khóa tài khoản.", request);
        }
        return createErrorResponse(CONFLICT, "Dữ liệu bị xung đột hoặc vi phạm ràng buộc toàn vẹn trong hệ thống.", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ResponseError> exception(Exception exception, HttpServletRequest request) {
        log.error("Unhandled error: {}", exception.getMessage(), exception);
        return createErrorResponse(INTERNAL_SERVER_ERROR, "Đã có lỗi xảy ra trong hệ thống. Vui lòng thử lại sau.", request);
    }

    private ResponseEntity<ResponseError> createErrorResponse(HttpStatus httpStatus, String message, HttpServletRequest request) {
        String path = (request != null) ? request.getRequestURI() : "";
        ResponseError responseError = new ResponseError(
                httpStatus.value(),
                httpStatus.getReasonPhrase(),
                message,
                path
        );
        return new ResponseEntity<>(responseError, httpStatus);
    }

    private String extractPath(WebRequest request) {
        if (request instanceof ServletWebRequest) {
            return ((ServletWebRequest) request).getRequest().getRequestURI();
        }
        return "";
    }
}
