package com.checkout.payment.gateway.controller;


import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.CommonExceptionHandler;
import com.checkout.payment.gateway.exception.EventProcessingException;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.service.PaymentGatewayService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@WebMvcTest(PaymentGatewayController.class)
@Import(CommonExceptionHandler.class)
class PaymentGatewayControllerTest {

  @Autowired
  private MockMvc mvc;

  @MockBean
  private PaymentGatewayService paymentGatewayService;

  @Test
  void whenPaymentWithIdExistThenCorrectPaymentIsReturned() throws Exception {
    PostPaymentResponse payment = new PostPaymentResponse();
    payment.setId(UUID.randomUUID());
    payment.setAmount(10);
    payment.setCurrency("USD");
    payment.setStatus(PaymentStatus.AUTHORIZED);
    payment.setExpiryMonth(12);
    payment.setExpiryYear(2024);
    payment.setCardNumberLastFour(4321);

    when(paymentGatewayService.getPaymentById(payment.getId())).thenReturn(payment);

    mvc.perform(MockMvcRequestBuilders.get("/payment/" + payment.getId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(payment.getStatus().getName()))
        .andExpect(jsonPath("$.cardNumberLastFour").value(payment.getCardNumberLastFour()))
        .andExpect(jsonPath("$.expiryMonth").value(payment.getExpiryMonth()))
        .andExpect(jsonPath("$.expiryYear").value(payment.getExpiryYear()))
        .andExpect(jsonPath("$.currency").value(payment.getCurrency()))
        .andExpect(jsonPath("$.amount").value(payment.getAmount()));
  }

  @Test
  void whenPaymentWithIdDoesNotExistThen404IsReturned() throws Exception {
    UUID missingId = UUID.randomUUID();
    when(paymentGatewayService.getPaymentById(missingId))
        .thenThrow(new EventProcessingException(HttpStatus.NOT_FOUND, "Page not found"));

    mvc.perform(MockMvcRequestBuilders.get("/payment/" + missingId))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("Page not found"));
  }

  @Test
  void whenPostPaymentIsValidThen200AndPaymentIsReturned() throws Exception {
    PostPaymentResponse paymentResponse = new PostPaymentResponse();
    paymentResponse.setId(UUID.randomUUID());
    paymentResponse.setStatus(PaymentStatus.AUTHORIZED);
    paymentResponse.setCardNumberLastFour(8877);
    paymentResponse.setExpiryMonth(12);
    paymentResponse.setExpiryYear(2099);
    paymentResponse.setCurrency("USD");
    paymentResponse.setAmount(1050);
    when(paymentGatewayService.processPayment(any())).thenReturn(paymentResponse);

    String requestBody = """
        {
          "card_number": "2222405343248877",
          "expiry_month": 12,
          "expiry_year": 2099,
          "currency": "USD",
          "amount": 1050,
          "cvv": "123"
        }
        """;

    mvc.perform(
            MockMvcRequestBuilders.post("/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").isNotEmpty())
        .andExpect(jsonPath("$.status").value(PaymentStatus.AUTHORIZED.getName()))
        .andExpect(jsonPath("$.cardNumberLastFour").value(8877))
        .andExpect(jsonPath("$.expiryMonth").value(12))
        .andExpect(jsonPath("$.expiryYear").value(2099))
        .andExpect(jsonPath("$.currency").value("USD"))
        .andExpect(jsonPath("$.amount").value(1050));
    verify(paymentGatewayService).processPayment(any());
  }

  @Test
  void whenPostPaymentIsInvalidThen400AndRejectedIsReturned() throws Exception {
    PostPaymentResponse paymentResponse = new PostPaymentResponse();
    paymentResponse.setStatus(PaymentStatus.REJECTED);
    paymentResponse.setCardNumberLastFour(1234);
    when(paymentGatewayService.processPayment(any())).thenReturn(paymentResponse);

    String requestBody = """
        {
          "card_number": "1234",
          "expiry_month": 12,
          "expiry_year": 2099,
          "currency": "USD",
          "amount": 1050,
          "cvv": "12"
        }
        """;

    mvc.perform(
            MockMvcRequestBuilders.post("/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
        .andExpect(jsonPath("$.cardNumberLastFour").value(1234));
    verify(paymentGatewayService).processPayment(any());
  }

  @Test
  void whenPostPaymentIsDeclinedThen200AndDeclinedIsReturned() throws Exception {
    PostPaymentResponse paymentResponse = new PostPaymentResponse();
    paymentResponse.setId(UUID.randomUUID());
    paymentResponse.setStatus(PaymentStatus.DECLINED);
    paymentResponse.setCardNumberLastFour(8878);
    paymentResponse.setExpiryMonth(12);
    paymentResponse.setExpiryYear(2099);
    paymentResponse.setCurrency("USD");
    paymentResponse.setAmount(1050);
    when(paymentGatewayService.processPayment(any())).thenReturn(paymentResponse);

    String requestBody = """
        {
          "card_number": "2222405343248878",
          "expiry_month": 12,
          "expiry_year": 2099,
          "currency": "USD",
          "amount": 1050,
          "cvv": "123"
        }
        """;

    mvc.perform(
            MockMvcRequestBuilders.post("/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").isNotEmpty())
        .andExpect(jsonPath("$.status").value(PaymentStatus.DECLINED.getName()))
        .andExpect(jsonPath("$.cardNumberLastFour").value(8878))
        .andExpect(jsonPath("$.expiryMonth").value(12))
        .andExpect(jsonPath("$.expiryYear").value(2099))
        .andExpect(jsonPath("$.currency").value("USD"))
        .andExpect(jsonPath("$.amount").value(1050));
    verify(paymentGatewayService).processPayment(any());
  }
}
