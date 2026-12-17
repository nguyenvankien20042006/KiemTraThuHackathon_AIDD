package com.pawcare.dto;

import com.pawcare.entity.KennelType;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import java.time.LocalDate;

public record StayResponse(
    Long id,
    String petName,
    String ownerName,
    KennelType kennelType,
    LocalDate checkInDate,
    int nights,
    int totalPrice,
    StayStatus status,
    int rescheduleCount,
    int totalFee,
    String loyaltyCode,
    int discount,
    Integer finalAmount) {

  public static StayResponse from(Stay stay) {
    return new StayResponse(
        stay.getId(),
        stay.getPetName(),
        stay.getOwnerName(),
        stay.getKennelType(),
        stay.getCheckInDate(),
        stay.getNights(),
        stay.getTotalPrice(),
        stay.getStatus(),
        stay.getRescheduleCount(),
        stay.getTotalFee(),
        stay.getLoyaltyCode(),
        stay.getDiscount(),
        stay.getFinalAmount());
  }
}
