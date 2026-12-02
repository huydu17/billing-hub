package vn.java.b2bsystem.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import vn.java.b2bsystem.dto.response.ResponseError;

import java.io.OutputStream;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@Slf4j
public class ExceptionUtils {

    public static void processError(HttpServletRequest request, HttpServletResponse response, String message, HttpStatus httpStatus) {
        if (response.isCommitted()) {
            log.warn("Response already committed. Skipping error writing for: {}", message);
            return;
        }
        try {
            String path = (request != null) ? request.getRequestURI() : "";
            ResponseError errorResponse = new ResponseError(
                    httpStatus.value(),
                    httpStatus.getReasonPhrase(),
                    message,
                    path
            );

            response.setContentType(APPLICATION_JSON_VALUE);
            response.setStatus(httpStatus.value());
            OutputStream out = response.getOutputStream();
            ObjectMapper mapper = new ObjectMapper();
            mapper.writeValue(out, errorResponse);
            out.flush();
        } catch (Exception exception) {
            log.error("Error writing JSON response: {}", exception.getMessage());
        }
    }

    public static void processError(HttpServletResponse response, String message, HttpStatus httpStatus) {
        processError(null, response, message, httpStatus);
    }
}
