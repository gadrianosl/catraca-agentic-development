package br.com.catraca.partner;

import org.springframework.http.HttpStatus;

public class PartnerApiException extends RuntimeException {
  private final HttpStatus status;
  private final String error;

  public PartnerApiException(HttpStatus status, String error) {
    super(error);
    this.status = status;
    this.error = error;
  }

  public HttpStatus status() { return status; }
  public String error() { return error; }
}
