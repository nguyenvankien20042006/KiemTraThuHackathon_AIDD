package com.pawcare.dto;

import java.time.LocalDate;

public record DailyReportResponse(
    LocalDate date,
    KennelCapacitySummary smallCapacity,
    KennelCapacitySummary largeCapacity,
    int completedCount,
    int totalPrice,
    int totalFee,
    int totalDiscount,
    int totalFinalAmount) {}
