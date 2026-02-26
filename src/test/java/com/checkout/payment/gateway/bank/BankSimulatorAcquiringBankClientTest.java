package com.checkout.payment.gateway.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

class BankSimulatorAcquiringBankClientTest {

  private BankSimulatorAcquiringBankClient bankClient;
  private MockWebServer mockWebServer;

  @BeforeEach
  void setUp() throws IOException {
    this.mockWebServer = new MockWebServer();
    this.mockWebServer.start();
    this.bankClient =
        new BankSimulatorAcquiringBankClient(
            RestClient.builder(), mockWebServer.url("/").toString());
  }

  @AfterEach
  void tearDown() throws IOException {
    mockWebServer.shutdown();
  }

  @Test
  void whenBankAuthorizesThenStatusIsAuthorized() throws InterruptedException {
    PostPaymentRequest request = validRequest("2222405343248877");

    mockWebServer.enqueue(
        new MockResponse()
            .setResponseCode(200)
            .addHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
            .setBody("{\"authorized\":true,\"authorization_code\":\"auth-code\"}"));

    PaymentStatus result = bankClient.process(request);
    RecordedRequest recordedRequest = mockWebServer.takeRequest();

    assertEquals(PaymentStatus.AUTHORIZED, result);
    assertEquals("POST", recordedRequest.getMethod());
    assertEquals("/payments", recordedRequest.getPath());
    String payload = recordedRequest.getBody().readUtf8();
    assertTrue(payload.contains("\"card_number\":\"2222405343248877\""));
    assertTrue(payload.contains("\"expiry_date\":\"12/2099\""));
    assertTrue(payload.contains("\"currency\":\"USD\""));
    assertTrue(payload.contains("\"amount\":1050"));
    assertTrue(payload.contains("\"cvv\":\"123\""));
  }

  @Test
  void whenBankDeclinesThenStatusIsDeclined() {
    PostPaymentRequest request = validRequest("2222405343248878");

    mockWebServer.enqueue(
        new MockResponse()
            .setResponseCode(200)
            .addHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
            .setBody("{\"authorized\":false,\"authorization_code\":\"\"}"));

    PaymentStatus result = bankClient.process(request);

    assertEquals(PaymentStatus.DECLINED, result);
  }

  @Test
  void whenBankReturns503ThenStatusIsDeclined() {
    PostPaymentRequest request = validRequest("2222405343248870");

    mockWebServer.enqueue(new MockResponse().setResponseCode(503));

    PaymentStatus result = bankClient.process(request);

    assertEquals(PaymentStatus.DECLINED, result);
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
