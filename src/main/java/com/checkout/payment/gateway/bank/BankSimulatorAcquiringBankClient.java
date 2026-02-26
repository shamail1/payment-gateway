package com.checkout.payment.gateway.bank;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.EventProcessingException;
import com.checkout.payment.gateway.model.BankPaymentRequest;
import com.checkout.payment.gateway.model.BankPaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class BankSimulatorAcquiringBankClient implements AcquiringBankClient {

  private static final Logger LOG =
      LoggerFactory.getLogger(BankSimulatorAcquiringBankClient.class);
  private static final String BANK_PAYMENTS_PATH = "/payments";

  private final RestClient restClient;

  public BankSimulatorAcquiringBankClient(
      RestClient.Builder restClientBuilder,
      @Value("${bank.simulator.base-url:http://localhost:8080}") String bankSimulatorBaseUrl) {
    this.restClient = restClientBuilder.baseUrl(bankSimulatorBaseUrl).build();
  }

  @Override
  public PaymentStatus process(PostPaymentRequest paymentRequest) {
    try {
      BankPaymentResponse responseBody =
          restClient
              .post()
              .uri(BANK_PAYMENTS_PATH)
              .body(BankPaymentRequest.from(paymentRequest))
              .retrieve()
              .body(BankPaymentResponse.class);

      if (responseBody == null) {
        throw new EventProcessingException(HttpStatus.BAD_GATEWAY, "Invalid response from bank");
      }

      return responseBody.isAuthorized() ? PaymentStatus.AUTHORIZED : PaymentStatus.DECLINED;
    } catch (RestClientResponseException ex) {
      LOG.warn("Received non-2xx response from bank with status {}", ex.getStatusCode(), ex);
      return PaymentStatus.DECLINED;
    } catch (ResourceAccessException ex) {
      throw new EventProcessingException(HttpStatus.BAD_GATEWAY, "Unable to reach acquiring bank");
    } catch (RestClientException ex) {
      throw new EventProcessingException(HttpStatus.BAD_GATEWAY, "Invalid response from bank");
    }
  }
}
