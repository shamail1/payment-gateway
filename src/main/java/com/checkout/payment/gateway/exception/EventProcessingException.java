package com.checkout.payment.gateway.exception;

import org.springframework.http.HttpStatus;

public class EventProcessingException extends RuntimeException {

  private final HttpStatus status;

  public EventProcessingException(String message) {
    this(HttpStatus.BAD_REQUEST, message);
  }

  public EventProcessingException(HttpStatus status, String message) {
    super(message);
    this.status = status;
  }

  public HttpStatus getStatus() {
    return status;
  }
}
