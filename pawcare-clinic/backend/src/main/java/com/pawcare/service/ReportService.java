package com.pawcare.service;

import com.pawcare.dto.DailyReportResponse;
import com.pawcare.dto.KennelCapacitySummary;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

  private final StayRepository stayRepository;

  public ReportService(StayRepository stayRepository) {
    this.stayRepository = stayRepository;
  }

  @Transactional(readOnly = true)
  public DailyReportResponse getDailyReport(String rawDate) {
    LocalDate date = DateValidation.parseStrictDate(rawDate, "date");

    int smallUsed =
        (int)
            stayRepository.countByCheckInDateAndKennelTypeAndStatus(
                date, KennelType.SMALL, StayStatus.BOOKED);
    int largeUsed =
        (int)
            stayRepository.countByCheckInDateAndKennelTypeAndStatus(
                date, KennelType.LARGE, StayStatus.BOOKED);

    KennelCapacitySummary smallCapacity =
        new KennelCapacitySummary(
            smallUsed,
            Math.max(0, StayService.MAX_CAPACITY_PER_TYPE - smallUsed),
            StayService.MAX_CAPACITY_PER_TYPE);
    KennelCapacitySummary largeCapacity =
        new KennelCapacitySummary(
            largeUsed,
            Math.max(0, StayService.MAX_CAPACITY_PER_TYPE - largeUsed),
            StayService.MAX_CAPACITY_PER_TYPE);

    List<Stay> completedStays =
        stayRepository.findByCheckInDateAndStatusOrderByIdAsc(date, StayStatus.COMPLETED);

    int totalPrice = 0;
    int totalFee = 0;
    int totalDiscount = 0;
    int totalFinalAmount = 0;
    for (Stay stay : completedStays) {
      totalPrice += stay.getTotalPrice();
      totalFee += stay.getTotalFee();
      totalDiscount += stay.getDiscount();
      totalFinalAmount += stay.getEffectiveFinalAmount();
    }

    return new DailyReportResponse(
        date,
        smallCapacity,
        largeCapacity,
        completedStays.size(),
        totalPrice,
        totalFee,
        totalDiscount,
        totalFinalAmount);
  }
}
