package wrathbrasil.exceptions;


import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import wrathbrasil.domain.dto.ErrorResponseEx;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponseEx> handleHttpMediaTypeNotSupportedException(
            HttpMediaTypeNotSupportedException ex,
            HttpServletRequest request
    ) {
        String unsupportedType = ex.getContentType() != null ? ex.getContentType().toString() : "unknown";
        String supportedTypes = ex.getSupportedMediaTypes().isEmpty()
                ? "none declared"
                : ex.getSupportedMediaTypes()
                .stream()
                .map(MediaType::toString)
                .collect(Collectors.joining(", "));

        ErrorResponseEx errorResponse = new ErrorResponseEx(
                "Content-Type '" + unsupportedType + "' is not supported for "
                        + request.getMethod() + " " + request.getRequestURI()
                        + ". Supported types: " + supportedTypes,
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                ZonedDateTime.now(ZoneId.of("Z")));

        return new ResponseEntity<>(errorResponse, HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErrorResponseEx> handleRegraNegocioException(RegraNegocioException ex) {
        ErrorResponseEx errorResponse = new ErrorResponseEx(
                ex.getMessage(),
                HttpStatus.BAD_REQUEST,
                ZonedDateTime.now(ZoneId.of("Z")));

        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

}
