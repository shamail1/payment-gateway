package com.checkout.payment.gateway.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import org.junit.jupiter.api.Test;

class DefaultPaymentRequestValidatorTest {

  private final DefaultPaymentRequestValidator validator = new DefaultPaymentRequestValidator();

  @Test
  void whenRequestIsValidThenValidatorReturnsValid() {
    PaymentValidationResult result = validator.validate(validRequest());

    assertTrue(result.isValid());
    assertTrue(result.getErrors().isEmpty());
  }

  @Test
  void whenRequestHasMultipleErrorsThenValidatorReturnsInvalid() {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setCardNumber("1234");
    request.setExpiryMonth(0);
    request.setExpiryYear(2020);
    request.setCurrency("AAA");
    request.setAmount(0);
    request.setCvv("1A");

    PaymentValidationResult result = validator.validate(request);

    assertFalse(result.isValid());
    assertTrue(result.getErrors().contains("card_number_length_invalid"));
    assertTrue(result.getErrors().contains("expiry_month_invalid"));
    assertTrue(result.getErrors().contains("currency_not_supported"));
    assertTrue(result.getErrors().contains("amount_invalid"));
    assertTrue(result.getErrors().contains("cvv_length_invalid"));
  }

  @Test
  void whenExpiryDateIsNotInFutureThenValidatorReturnsInvalid() {
    PostPaymentRequest request = validRequest();
    request.setExpiryMonth(1);
    request.setExpiryYear(2020);

    PaymentValidationResult result = validator.validate(request);

    assertFalse(result.isValid());
    assertTrue(result.getErrors().contains("expiry_date_not_in_future"));
  }

  @Test
  void whenCurrencyHasWhitespaceAndLowercaseThenValidatorNormalizesIt() {
    PostPaymentRequest request = validRequest();
    request.setCurrency(" usd ");

    PaymentValidationResult result = validator.validate(request);

    assertTrue(result.isValid());
  }

  private PostPaymentRequest validRequest() {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setCardNumber("2222405343248877");
    request.setExpiryMonth(12);
    request.setExpiryYear(2099);
    request.setCurrency("USD");
    request.setAmount(1050);
    request.setCvv("123");
    return request;
  }
}