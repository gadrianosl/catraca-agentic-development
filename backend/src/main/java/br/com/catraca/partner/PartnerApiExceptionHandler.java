package br.com.catraca.partner;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = PartnerApiController.class)
public class PartnerApiExceptionHandler {
  @ExceptionHandler(PartnerApiException.class)
  public org.springframework.http.ResponseEntity<Map<String, String>> partnerError(PartnerApiException exception) {
    return org.springframework.http.ResponseEntity.status(exception.status())
      .body(Map.of("error", exception.error()));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public org.springframework.http.ResponseEntity<Map<String, String>> invalidBody() {
    return org.springframework.http.ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
      .body(Map.of("error", "invalid_request"));
  }
}
