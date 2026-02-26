package com.checkout.payment.gateway.validation;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class DefaultPaymentRequestValidator implements PaymentRequestValidator {

  private static final Set<String> SUPPORTED_CURRENCIES = Set.of("USD", "EUR", "GBP");
  private static final int MIN_CARD_NUMBER_LENGTH = 14;
  private static final int MAX_CARD_NUMBER_LENGTH = 19;
  private static final int MIN_EXPIRY_MONTH = 1;
  private static final int MAX_EXPIRY_MONTH = 12;
  private static final int MIN_EXPIRY_YEAR = 1;
  private static final int MAX_EXPIRY_YEAR = 9999;
  private static final int MIN_CVV_LENGTH = 3;
  private static final int MAX_CVV_LENGTH = 4;
  private static final int CURRENCY_LENGTH = 3;

  @Override
  public PaymentValidationResult validate(PostPaymentRequest paymentRequest) {
    List<String> errors = new ArrayList<>();
    if (paymentRequest == null) {
      return invalidWithSingleError("request_body_required");
    }

    validateCardNumber(paymentRequest.getCardNumber(), errors);
    validateExpiry(paymentRequest.getExpiryMonth(), paymentRequest.getExpiryYear(), errors);
    validateCurrency(paymentRequest.getCurrency(), errors);
    validateAmount(paymentRequest.getAmount(), errors);
    validateCvv(paymentRequest.getCvv(), errors);

    if (errors.isEmpty()) {
      return PaymentValidationResult.valid();
    }

    return PaymentValidationResult.invalid(errors);
  }

  private PaymentValidationResult invalidWithSingleError(String error) {
    List<String> errors = new ArrayList<>();
    errors.add(error);
    return PaymentValidationResult.invalid(errors);
  }

  private void validateCardNumber(String cardNumber, List<String> errors) {
    if (isBlank(cardNumber)) {
      errors.add("card_number_required");
      return;
    }

    if (cardNumber.length() < MIN_CARD_NUMBER_LENGTH || cardNumber.length() > MAX_CARD_NUMBER_LENGTH) {
      errors.add("card_number_length_invalid");
      return;
    }

    if (!cardNumber.chars().allMatch(Character::isDigit)) {
      errors.add("card_number_not_numeric");
    }
  }

  private void validateExpiry(Integer expiryMonth, Integer expiryYear, List<String> errors) {
    if (expiryMonth == null) {
      errors.add("expiry_month_required");
    } else if (!isValidMonth(expiryMonth)) {
      errors.add("expiry_month_invalid");
    }

    if (expiryYear == null) {
      errors.add("expiry_year_required");
    } else if (!isValidYear(expiryYear)) {
      errors.add("expiry_year_invalid");
    }

    if (isValidMonth(expiryMonth)
        && isValidYear(expiryYear)
        && !YearMonth.of(expiryYear, expiryMonth).isAfter(YearMonth.now())) {
      errors.add("expiry_date_not_in_future");
    }
  }

  private void validateCurrency(String currency, List<String> errors) {
    String normalizedCurrency = normalizeCurrency(currency);
    if (isBlank(normalizedCurrency)) {
      errors.add("currency_required");
      return;
    }

    if (normalizedCurrency.length() != CURRENCY_LENGTH) {
      errors.add("currency_length_invalid");
      return;
    }

    if (!SUPPORTED_CURRENCIES.contains(normalizedCurrency)) {
      errors.add("currency_not_supported");
    }
  }

  private void validateAmount(Integer amount, List<String> errors) {
    if (amount == null) {
      errors.add("amount_required");
    } else if (amount <= 0) {
      errors.add("amount_invalid");
    }
  }

  private void validateCvv(String cvv, List<String> errors) {
    if (isBlank(cvv)) {
      errors.add("cvv_required");
      return;
    }

    if (cvv.length() < MIN_CVV_LENGTH || cvv.length() > MAX_CVV_LENGTH) {
      errors.add("cvv_length_invalid");
      return;
    }

    if (!cvv.chars().allMatch(Character::isDigit)) {
      errors.add("cvv_not_numeric");
    }
  }

  private boolean isValidMonth(Integer month) {
    return month != null && month >= MIN_EXPIRY_MONTH && month <= MAX_EXPIRY_MONTH;
  }

  private boolean isValidYear(Integer year) {
    return year != null && year >= MIN_EXPIRY_YEAR && year <= MAX_EXPIRY_YEAR;
  }

  private String normalizeCurrency(String currency) {
    if (currency == null) {
      return null;
    }
    return currency.trim().toUpperCase(Locale.ROOT);
  }

  private boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
  }
}
