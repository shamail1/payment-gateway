package com.checkout.payment.gateway.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.checkout.payment.gateway.bank.AcquiringBankClient;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.InMemoryPaymentsRepository;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import com.checkout.payment.gateway.validation.PaymentRequestValidator;
import com.checkout.payment.gateway.validation.PaymentValidationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class PaymentGatewayServiceTest {

  private PaymentsRepository paymentsRepository;
  private PaymentRequestValidator paymentRequestValidator;
  private AcquiringBankClient acquiringBankClient;
  private PaymentGatewayService paymentGatewayService;

  @BeforeEach
  void setUp() {
    this.paymentsRepository = new InMemoryPaymentsRepository();
    this.paymentRequestValidator = Mockito.mock(PaymentRequestValidator.class);
    this.acquiringBankClient = Mockito.mock(AcquiringBankClient.class);
    this.paymentGatewayService =
        new PaymentGatewayService(paymentsRepository, paymentRequestValidator, acquiringBankClient);
  }

  @Test
  void whenBankAuthorizesPaymentThenPaymentIsStoredAsAuthorized() {
    PostPaymentRequest request = validRequest("2222405343248877");
    when(paymentRequestValidator.validate(request)).thenReturn(PaymentValidationResult.valid());
    when(acquiringBankClient.process(request)).thenReturn(PaymentStatus.AUTHORIZED);

    PostPaymentResponse response = paymentGatewayService.processPayment(request);

    assertNotNull(response.getId());
    assertEquals(PaymentStatus.AUTHORIZED, response.getStatus());
    assertEquals(8877, response.getCardNumberLastFour());
    assertEquals(12, response.getExpiryMonth());
    assertEquals(2099, response.getExpiryYear());
    assertEquals("USD", response.getCurrency());
    assertEquals(1050, response.getAmount());
    assertEquals(1, paymentsRepository.size());
    assertTrue(paymentsRepository.get(response.getId()).isPresent());
    verify(acquiringBankClient).process(request);
  }

  @Test
  void whenBankDeclinesPaymentThenPaymentIsStoredAsDeclined() {
    PostPaymentRequest request = validRequest("2222405343248878");
    when(paymentRequestValidator.validate(request)).thenReturn(PaymentValidationResult.valid());
    when(acquiringBankClient.process(request)).thenReturn(PaymentStatus.DECLINED);

    PostPaymentResponse response = paymentGatewayService.processPayment(request);

    assertNotNull(response.getId());
    assertEquals(PaymentStatus.DECLINED, response.getStatus());
    assertEquals(1, paymentsRepository.size());
    assertTrue(paymentsRepository.get(response.getId()).isPresent());
  }

  @Test
  void whenRequestIsInvalidThenPaymentIsRejectedAndBankIsNotCalled() {
    PostPaymentRequest request = validRequest("1234");
    when(paymentRequestValidator.validate(request))
        .thenReturn(PaymentValidationResult.invalid(java.util.List.of("card_number_length_invalid")));

    PostPaymentResponse response = paymentGatewayService.processPayment(request);

    assertNull(response.getId());
    assertEquals(PaymentStatus.REJECTED, response.getStatus());
    assertEquals(0, paymentsRepository.size());
    verify(acquiringBankClient, never()).process(request);
  }

  private PostPaymentRequest validRequest(String cardNumber) {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setCardNumber(cardNumber);
    request.setExpiryMonth(12);
    request.setExpiryYear(2099);
    request.setCurrency("USD");
    request.setAmount(1050);
    request.setCvv("123");
    return request;
  }
}
