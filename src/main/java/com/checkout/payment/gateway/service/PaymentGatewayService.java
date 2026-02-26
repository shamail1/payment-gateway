package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.bank.AcquiringBankClient;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.EventProcessingException;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import com.checkout.payment.gateway.validation.PaymentRequestValidator;
import com.checkout.payment.gateway.validation.PaymentValidationResult;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class PaymentGatewayService {

  private static final Logger LOG = LoggerFactory.getLogger(PaymentGatewayService.class);

  private final PaymentsRepository paymentsRepository;
  private final PaymentRequestValidator paymentRequestValidator;
  private final AcquiringBankClient acquiringBankClient;

  public PaymentGatewayService(
      PaymentsRepository paymentsRepository,
      PaymentRequestValidator paymentRequestValidator,
      AcquiringBankClient acquiringBankClient) {
    this.paymentsRepository = paymentsRepository;
    this.paymentRequestValidator = paymentRequestValidator;
    this.acquiringBankClient = acquiringBankClient;
  }

  public PostPaymentResponse getPaymentById(UUID id) {
    LOG.debug("Requesting access to payment with ID {}", id);
    return paymentsRepository
        .get(id)
        .orElseThrow(() -> new EventProcessingException(HttpStatus.NOT_FOUND, "Page not found"));
  }

  public PostPaymentResponse processPayment(PostPaymentRequest paymentRequest) {
    PaymentValidationResult validationResult = paymentRequestValidator.validate(paymentRequest);
    if (!validationResult.isValid()) {
      LOG.debug(
          "Rejected payment request due to validation errors: {}",
          validationResult.getErrors());
      return createRejectedResponse(paymentRequest);
    }

    PaymentStatus status = acquiringBankClient.process(paymentRequest);
    PostPaymentResponse paymentResponse =
        createPaymentResponse(UUID.randomUUID(), paymentRequest, status);
    paymentsRepository.add(paymentResponse);
    return paymentResponse;
  }

  private PostPaymentResponse createPaymentResponse(
      UUID id, PostPaymentRequest paymentRequest, PaymentStatus status) {
    PostPaymentResponse response = new PostPaymentResponse();
    response.setId(id);
    response.setStatus(status);
    response.setCardNumberLastFour(extractLastFour(paymentRequest.getCardNumber()));
    response.setExpiryMonth(paymentRequest.getExpiryMonth());
    response.setExpiryYear(paymentRequest.getExpiryYear());
    response.setCurrency(normalizeCurrency(paymentRequest.getCurrency()));
    response.setAmount(paymentRequest.getAmount());
    return response;
  }

  private PostPaymentResponse createRejectedResponse(PostPaymentRequest paymentRequest) {
    PostPaymentResponse response = new PostPaymentResponse();
    response.setStatus(PaymentStatus.REJECTED);

    if (paymentRequest == null) {
      return response;
    }

    response.setCardNumberLastFour(extractLastFour(paymentRequest.getCardNumber()));
    if (paymentRequest.getExpiryMonth() != null) {
      response.setExpiryMonth(paymentRequest.getExpiryMonth());
    }
    if (paymentRequest.getExpiryYear() != null) {
      response.setExpiryYear(paymentRequest.getExpiryYear());
    }
    response.setCurrency(normalizeCurrency(paymentRequest.getCurrency()));
    if (paymentRequest.getAmount() != null) {
      response.setAmount(paymentRequest.getAmount());
    }

    return response;
  }

  private String normalizeCurrency(String currency) {
    if (currency == null) {
      return null;
    }
    return currency.trim().toUpperCase(Locale.ROOT);
  }

  private int extractLastFour(String cardNumber) {
    if (cardNumber == null) {
      return 0;
    }

    String digitsOnly = cardNumber.replaceAll("\\D", "");
    if (digitsOnly.length() < 4) {
      return 0;
    }

    return Integer.parseInt(digitsOnly.substring(digitsOnly.length() - 4));
  }

}
