package com.checkout.payment.gateway.validation;

import java.util.Collections;
import java.util.List;

public class PaymentValidationResult {

  private static final PaymentValidationResult VALID_RESULT =
      new PaymentValidationResult(true, List.of());

  private final boolean valid;
  private final List<String> errors;

  private PaymentValidationResult(boolean valid, List<String> errors) {
    this.valid = valid;
    this.errors = Collections.unmodifiableList(List.copyOf(errors));
  }

  public static PaymentValidationResult valid() {
    return VALID_RESULT;
  }

  public static PaymentValidationResult invalid(List<String> errors) {
    return new PaymentValidationResult(false, errors);
  }

  public boolean isValid() {
    return valid;
  }

  public List<String> getErrors() {
    return errors;
  }
}
