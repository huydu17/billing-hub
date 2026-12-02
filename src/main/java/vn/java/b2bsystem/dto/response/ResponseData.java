package vn.java.b2bsystem.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;

import java.io.Serializable;

/**
 * Standard API Response for Successful operations (TayJava style).
 *
 * @param <T> DTO or payload type
 */
@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ResponseData<T> implements Serializable {

    private final int status;
    private final String message;
    private T data;

    /**
     * Response containing data (GET, POST, PUT).
     */
    public ResponseData(int status, String message, T data) {
        this.status = status;
        this.message = message;
        this.data = data;
    }

    /**
     * Response without data (DELETE, or void operations).
     */
    public ResponseData(int status, String message) {
        this.status = status;
        this.message = message;
    }
}
