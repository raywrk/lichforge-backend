package wrathbrasil.domain.dto;

import org.springframework.http.HttpStatus;

import java.time.ZonedDateTime;

public record ErrorResponseEx(String message, HttpStatus httpStatus, ZonedDateTime timestamp) {
}

