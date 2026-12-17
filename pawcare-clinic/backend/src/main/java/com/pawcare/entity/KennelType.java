package com.pawcare.entity;

import com.pawcare.exception.ApiException;
import java.util.Locale;
import org.springframework.http.HttpStatus;

public enum KennelType {
  SMALL(200_000),
  LARGE(250_000);

  private final int pricePerNight;

  KennelType(int pricePerNight) {
    this.pricePerNight = pricePerNight;
  }

  public int getPricePerNight() {
    return pricePerNight;
  }

  public static KennelType fromRaw(String raw) {
    if (raw == null || raw.trim().isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "kennelType must be SMALL or LARGE");
    }
    try {
      return KennelType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "kennelType must be SMALL or LARGE");
    }
  }
}
