package com.checkout.payment.gateway.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class PaymentGatewayIntegrationTest {

  private static final Path BANK_SIMULATOR_CONFIG_PATH =
      Paths.get("imposters", "bank_simulator.ejs").toAbsolutePath();

  @Container
  private static final GenericContainer<?> BANK_SIMULATOR =
      new GenericContainer<>("bbyars/mountebank:2.8.1")
          .withExposedPorts(8080)
          .withCopyFileToContainer(
              MountableFile.forHostPath(BANK_SIMULATOR_CONFIG_PATH),
              "/imposters/bank_simulator.ejs")
          .withCommand("--configfile", "/imposters/bank_simulator.ejs", "--allowInjection");

  @DynamicPropertySource
  static void registerProperties(DynamicPropertyRegistry registry) {
    registry.add(
        "bank.simulator.base-url",
        () -> "http://" + BANK_SIMULATOR.getHost() + ":" + BANK_SIMULATOR.getMappedPort(8080));
  }

  @LocalServerPort
  private int localPort;

  @Autowired
  private RestClient.Builder restClientBuilder;

  @Autowired
  private ObjectMapper objectMapper;

  private RestClient restClient;

  @BeforeEach
  void setUp() {
    this.restClient = restClientBuilder.baseUrl("http://localhost:" + localPort).build();
  }

  @Test
  void whenAuthorizedPaymentIsProcessedThenItCanBeRetrievedById() throws Exception {
    ResponseEntity<String> processResponse =
        post("/payments", validRequestForCard("2222405343248877"));

    assertEquals(HttpStatus.OK, processResponse.getStatusCode());
    JsonNode processBody = objectMapper.readTree(processResponse.getBody());
    assertEquals("Authorized", processBody.get("status").asText());
    assertEquals(8877, processBody.get("cardNumberLastFour").asInt());
    assertNotNull(processBody.get("id"));
    String paymentId = processBody.get("id").asText();
    assertTrue(!paymentId.isBlank());

    ResponseEntity<String> getResponse = get("/payments/" + paymentId);

    assertEquals(HttpStatus.OK, getResponse.getStatusCode());
    JsonNode getBody = objectMapper.readTree(getResponse.getBody());
    assertEquals(paymentId, getBody.get("id").asText());
    assertEquals("Authorized", getBody.get("status").asText());
    assertEquals(8877, getBody.get("cardNumberLastFour").asInt());
    assertEquals(12, getBody.get("expiryMonth").asInt());
    assertEquals(2099, getBody.get("expiryYear").asInt());
    assertEquals("USD", getBody.get("currency").asText());
    assertEquals(1050, getBody.get("amount").asInt());
  }

  @Test
  void whenBankDeclinesPaymentThenGatewayReturnsDeclined() throws Exception {
    ResponseEntity<String> response = post("/payments", validRequestForCard("2222405343248878"));

    assertEquals(HttpStatus.OK, response.getStatusCode());
    JsonNode body = objectMapper.readTree(response.getBody());
    assertEquals("Declined", body.get("status").asText());
    assertEquals(8878, body.get("cardNumberLastFour").asInt());
    assertNotNull(body.get("id"));
    assertTrue(!body.get("id").asText().isBlank());
  }

  @Test
  void whenBankReturns503ThenGatewayMapsResponseToDeclined() throws Exception {
    ResponseEntity<String> response = post("/payments", validRequestForCard("2222405343248870"));

    assertEquals(HttpStatus.OK, response.getStatusCode());
    JsonNode body = objectMapper.readTree(response.getBody());
    assertEquals("Declined", body.get("status").asText());
    assertEquals(8870, body.get("cardNumberLastFour").asInt());
    assertNotNull(body.get("id"));
    assertTrue(!body.get("id").asText().isBlank());
  }

  @Test
  void whenPaymentRequestIsInvalidThenGatewayReturnsRejected() throws Exception {
    Map<String, Object> invalidRequest = new HashMap<>();
    invalidRequest.put("card_number", "1234");
    invalidRequest.put("expiry_month", 12);
    invalidRequest.put("expiry_year", 2099);
    invalidRequest.put("currency", "USD");
    invalidRequest.put("amount", 1050);
    invalidRequest.put("cvv", "12");

    ResponseEntity<String> response = post("/payments", invalidRequest);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    JsonNode body = objectMapper.readTree(response.getBody());
    assertEquals("Rejected", body.get("status").asText());
    assertEquals(1234, body.get("cardNumberLastFour").asInt());
  }

  private Map<String, Object> validRequestForCard(String cardNumber) {
    Map<String, Object> request = new HashMap<>();
    request.put("card_number", cardNumber);
    request.put("expiry_month", 12);
    request.put("expiry_year", 2099);
    request.put("currency", "USD");
    request.put("amount", 1050);
    request.put("cvv", "123");
    return request;
  }

  private ResponseEntity<String> post(String path, Object body) {
    return restClient
        .post()
        .uri(path)
        .body(body)
        .retrieve()
        .onStatus(HttpStatusCode::isError, (request, response) -> {})
        .toEntity(String.class);
  }

  private ResponseEntity<String> get(String path) {
    return restClient
        .get()
        .uri(path)
        .retrieve()
        .onStatus(HttpStatusCode::isError, (request, response) -> {})
        .toEntity(String.class);
  }
}
