package com.checkout.payment.gateway.validation;

import com.checkout.payment.gateway.model.PostPaymentRequest;

public interface PaymentRequestValidator {

  PaymentValidationResult validate(PostPaymentRequest paymentRequest);
}
