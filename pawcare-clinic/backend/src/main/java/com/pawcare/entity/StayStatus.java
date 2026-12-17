package com.pawcare.entity;

import com.pawcare.exception.ApiException;
import java.util.Locale;
import org.springframework.http.HttpStatus;

public enum StayStatus {
  BOOKED,
  CANCELLED,
  COMPLETED;

  public static StayStatus fromRaw(String raw) {
    if (raw == null || raw.trim().isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "status must be BOOKED, CANCELLED, or COMPLETED");
    }
    try {
      return StayStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "status must be BOOKED, CANCELLED, or COMPLETED");
    }
  }
}
