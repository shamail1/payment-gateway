package com.checkout.payment.gateway.repository;

import com.checkout.payment.gateway.model.PostPaymentResponse;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile({"default", "local", "test"})
public class InMemoryPaymentsRepository implements PaymentsRepository {

  private final Map<UUID, PostPaymentResponse> payments = new ConcurrentHashMap<>();

  @Override
  public void add(PostPaymentResponse payment) {
    payments.put(payment.getId(), payment);
  }

  @Override
  public Optional<PostPaymentResponse> get(UUID id) {
    return Optional.ofNullable(payments.get(id));
  }

  @Override
  public int size() {
    return payments.size();
  }
}
