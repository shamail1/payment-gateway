package com.checkout.payment.gateway.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InMemoryPaymentsRepositoryTest {

  private InMemoryPaymentsRepository repository;

  @BeforeEach
  void setUp() {
    this.repository = new InMemoryPaymentsRepository();
  }

  @Test
  void whenPaymentAddedThenItCanBeRetrievedAndSizeIsOne() {
    PostPaymentResponse payment = createPayment(UUID.randomUUID(), PaymentStatus.AUTHORIZED, 4321);

    repository.add(payment);

    assertEquals(1, repository.size());
    assertTrue(repository.get(payment.getId()).isPresent());
    assertEquals(payment.getStatus(), repository.get(payment.getId()).orElseThrow().getStatus());
    assertEquals(
        payment.getCardNumberLastFour(),
        repository.get(payment.getId()).orElseThrow().getCardNumberLastFour());
  }

  @Test
  void whenPaymentIdDoesNotExistThenGetReturnsEmpty() {
    assertFalse(repository.get(UUID.randomUUID()).isPresent());
  }

  @Test
  void whenSameIdAddedTwiceThenLatestValueIsStoredAndSizeDoesNotIncrease() {
    UUID id = UUID.randomUUID();
    PostPaymentResponse first = createPayment(id, PaymentStatus.AUTHORIZED, 1111);
    PostPaymentResponse second = createPayment(id, PaymentStatus.DECLINED, 2222);

    repository.add(first);
    repository.add(second);

    assertEquals(1, repository.size());
    PostPaymentResponse stored = repository.get(id).orElseThrow();
    assertEquals(PaymentStatus.DECLINED, stored.getStatus());
    assertEquals(2222, stored.getCardNumberLastFour());
  }

  private PostPaymentResponse createPayment(UUID id, PaymentStatus status, int lastFour) {
    PostPaymentResponse payment = new PostPaymentResponse();
    payment.setId(id);
    payment.setStatus(status);
    payment.setCardNumberLastFour(lastFour);
    payment.setExpiryMonth(12);
    payment.setExpiryYear(2099);
    payment.setCurrency("USD");
    payment.setAmount(100);
    return payment;
  }
}
