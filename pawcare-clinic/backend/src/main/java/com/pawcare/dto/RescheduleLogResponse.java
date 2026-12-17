package com.pawcare.dto;

import com.pawcare.entity.RescheduleLog;
import java.time.LocalDate;

public record RescheduleLogResponse(
    Long id,
    Long stayId,
    LocalDate oldDate,
    LocalDate newDate,
    long daysBefore,
    int fee,
    LocalDate performedDate) {

  public static RescheduleLogResponse from(RescheduleLog log) {
    return new RescheduleLogResponse(
        log.getId(),
        log.getStay().getId(),
        log.getOldDate(),
        log.getNewDate(),
        log.getDaysBefore(),
        log.getFee(),
        log.getPerformedDate());
  }
}
