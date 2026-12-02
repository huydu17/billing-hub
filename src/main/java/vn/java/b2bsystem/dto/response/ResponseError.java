package vn.java.b2bsystem.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * Standard API Response for Errors/Exceptions (TayJava style).
 * Includes timestamp, status, error, message, and path for high traceability.
 */
@Getter
@Setter
public class ResponseError implements Serializable {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSXXX", timezone = "Asia/Ho_Chi_Minh")
    private Date timestamp;
    private int status;
    private String error;
    private String message;
    private String path;

    public ResponseError(int status, String error, String message, String path) {
        this.timestamp = new Date();
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
    }
}
