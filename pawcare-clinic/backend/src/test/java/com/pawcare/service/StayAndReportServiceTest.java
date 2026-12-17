package com.pawcare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.pawcare.dto.CompleteStayRequest;
import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.DailyReportResponse;
import com.pawcare.dto.RescheduleResponse;
import com.pawcare.dto.RescheduleStayRequest;
import com.pawcare.dto.StayResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.RescheduleLog;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import com.pawcare.exception.ApiException;
import com.pawcare.repository.RescheduleLogRepository;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class StayAndReportServiceTest {

  @Mock private StayRepository stayRepository;
  @Mock private RescheduleLogRepository rescheduleLogRepository;

  private StayService stayService;
  private ReportService reportService;

  @BeforeEach
  void setUp() {
    TodayProvider todayProvider = new TodayProvider("2026-12-20");
    stayService = new StayService(stayRepository, rescheduleLogRepository, todayProvider);
    reportService = new ReportService(stayRepository);
  }

  @Test
  void listStays_trimsPetNameAndRejectsInvalidStatus() {
    Stay milo = stay(1L, "Milo", KennelType.SMALL, "2026-12-25", 2, 400_000, StayStatus.BOOKED);
    when(stayRepository.searchStays("milo", null)).thenReturn(List.of(milo));

    List<StayResponse> found = stayService.listStays("  milo  ", null);
    assertEquals(1, found.size());
    assertEquals("Milo", found.get(0).petName());

    ApiException ex =
        assertThrows(ApiException.class, () -> stayService.listStays(null, "PENDING"));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
  }

  @Test
  void createStay_validatesDatesNightsAndCapacity() {
    ApiException badCalendar =
        assertThrows(
            ApiException.class,
            () ->
                stayService.createStay(
                    new CreateStayRequest("Bim", "An", "SMALL", "2026-02-31", 2)));
    assertEquals(HttpStatus.BAD_REQUEST, badCalendar.getStatus());

    ApiException pastDate =
        assertThrows(
            ApiException.class,
            () ->
                stayService.createStay(
                    new CreateStayRequest("Bim", "An", "SMALL", "2026-12-19", 2)));
    assertEquals(HttpStatus.BAD_REQUEST, pastDate.getStatus());

    ApiException badNights =
        assertThrows(
            ApiException.class,
            () ->
                stayService.createStay(
                    new CreateStayRequest("Bim", "An", "SMALL", "2026-12-24", 31)));
    assertEquals(HttpStatus.BAD_REQUEST, badNights.getStatus());

    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            LocalDate.of(2026, 12, 26), KennelType.SMALL, StayStatus.BOOKED))
        .thenReturn(4L);
    ApiException fullCapacity =
        assertThrows(
            ApiException.class,
            () ->
                stayService.createStay(
                    new CreateStayRequest("Bim", "An", "SMALL", "2026-12-26", 2)));
    assertEquals(HttpStatus.CONFLICT, fullCapacity.getStatus());

    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            LocalDate.of(2026, 12, 26), KennelType.LARGE, StayStatus.BOOKED))
        .thenReturn(0L);
    when(stayRepository.save(any(Stay.class)))
        .thenAnswer(
            inv -> {
              Stay s = inv.getArgument(0);
              s.setId(10L);
              return s;
            });

    StayResponse created =
        stayService.createStay(new CreateStayRequest("  Rex ", " Binh ", "LARGE", "2026-12-26", 3));
    assertEquals(750_000, created.totalPrice());
    assertEquals(StayStatus.BOOKED, created.status());
  }

  @Test
  void cancelStay_blocksNonBookedAndNotFound() {
    when(stayRepository.findById(99L)).thenReturn(Optional.empty());
    ApiException notFound = assertThrows(ApiException.class, () -> stayService.cancelStay(99L));
    assertEquals(HttpStatus.NOT_FOUND, notFound.getStatus());

    Stay cancelled = stay(4L, "Kiki", KennelType.SMALL, "2026-12-28", 1, 200_000, StayStatus.CANCELLED);
    when(stayRepository.findById(4L)).thenReturn(Optional.of(cancelled));
    ApiException conflict = assertThrows(ApiException.class, () -> stayService.cancelStay(4L));
    assertEquals(HttpStatus.CONFLICT, conflict.getStatus());
  }

  @Test
  void rescheduleStay_calculatesFeeTiersAndEnforcesLimits() {
    // >= 3 days: 0%
    Stay milo = stay(1L, "Milo", KennelType.SMALL, "2026-12-25", 2, 400_000, StayStatus.BOOKED);
    when(stayRepository.findById(1L)).thenReturn(Optional.of(milo));
    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            LocalDate.of(2026, 12, 29), KennelType.SMALL, StayStatus.BOOKED))
        .thenReturn(0L);
    when(stayRepository.save(any(Stay.class))).thenAnswer(inv -> inv.getArgument(0));
    when(rescheduleLogRepository.save(any(RescheduleLog.class))).thenAnswer(inv -> inv.getArgument(0));
    when(rescheduleLogRepository.findByStayIdOrderByIdAsc(1L))
        .thenReturn(
            List.of(
                new RescheduleLog(
                    milo,
                    LocalDate.of(2026, 12, 25),
                    LocalDate.of(2026, 12, 29),
                    5,
                    0,
                    LocalDate.of(2026, 12, 20))));

    RescheduleResponse freeRes =
        stayService.rescheduleStay(1L, new RescheduleStayRequest("2026-12-29"));
    assertEquals(0, freeRes.fee());
    assertEquals(1, freeRes.stay().rescheduleCount());

    // 1-2 days: 15%
    Stay bong = stay(2L, "Bong", KennelType.SMALL, "2026-12-22", 3, 600_000, StayStatus.BOOKED);
    when(stayRepository.findById(2L)).thenReturn(Optional.of(bong));
    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            LocalDate.of(2026, 12, 29), KennelType.SMALL, StayStatus.BOOKED))
        .thenReturn(0L);
    when(rescheduleLogRepository.findByStayIdOrderByIdAsc(2L)).thenReturn(List.of());

    RescheduleResponse fee15 =
        stayService.rescheduleStay(2L, new RescheduleStayRequest("2026-12-29"));
    assertEquals(90_000, fee15.fee());

    // 0 days: 30%
    Stay lucky = stay(3L, "Lucky", KennelType.LARGE, "2026-12-20", 2, 500_000, StayStatus.BOOKED);
    when(stayRepository.findById(3L)).thenReturn(Optional.of(lucky));
    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            LocalDate.of(2026, 12, 26), KennelType.LARGE, StayStatus.BOOKED))
        .thenReturn(0L);
    when(rescheduleLogRepository.findByStayIdOrderByIdAsc(3L)).thenReturn(List.of());

    RescheduleResponse fee30 =
        stayService.rescheduleStay(3L, new RescheduleStayRequest("2026-12-26"));
    assertEquals(150_000, fee30.fee());

    // 3rd reschedule blocked -> 409
    milo.setRescheduleCount(2);
    ApiException limitEx =
        assertThrows(
            ApiException.class,
            () -> stayService.rescheduleStay(1L, new RescheduleStayRequest("2026-12-30")));
    assertEquals(HttpStatus.CONFLICT, limitEx.getStatus());

    // Overdue stay (< 0 days) -> 409
    Stay overdue = stay(11L, "Old", KennelType.SMALL, "2026-12-19", 1, 200_000, StayStatus.BOOKED);
    when(stayRepository.findById(11L)).thenReturn(Optional.of(overdue));
    ApiException overdueEx =
        assertThrows(
            ApiException.class,
            () -> stayService.rescheduleStay(11L, new RescheduleStayRequest("2026-12-23")));
    assertEquals(HttpStatus.CONFLICT, overdueEx.getStatus());
  }

  @Test
  void completeStay_appliesPaw10WithCapAndRejectsInvalidCases() {
    Stay bigStay = stay(20L, "Boss", KennelType.LARGE, "2026-12-25", 10, 2_500_000, StayStatus.BOOKED);
    bigStay.setTotalFee(150_000);
    when(stayRepository.findById(20L)).thenReturn(Optional.of(bigStay));
    when(stayRepository.save(any(Stay.class))).thenAnswer(inv -> inv.getArgument(0));

    StayResponse completed =
        stayService.completeStay(20L, new CompleteStayRequest("PAW10"));
    assertEquals(100_000, completed.discount());
    assertEquals(2_550_000, completed.finalAmount());
    assertEquals(StayStatus.COMPLETED, completed.status());

    // 1-night stay with PAW10 -> 400
    Stay oneNight = stay(21L, "Tiny", KennelType.SMALL, "2026-12-25", 1, 200_000, StayStatus.BOOKED);
    when(stayRepository.findById(21L)).thenReturn(Optional.of(oneNight));
    ApiException shortEx =
        assertThrows(
            ApiException.class,
            () -> stayService.completeStay(21L, new CompleteStayRequest("PAW10")));
    assertEquals(HttpStatus.BAD_REQUEST, shortEx.getStatus());

    // Invalid code -> 400
    ApiException badCode =
        assertThrows(
            ApiException.class,
            () -> stayService.completeStay(21L, new CompleteStayRequest("BADCODE")));
    assertEquals(HttpStatus.BAD_REQUEST, badCode.getStatus());

    // No code -> discount 0
    StayResponse noCode = stayService.completeStay(21L, new CompleteStayRequest("   "));
    assertEquals(0, noCode.discount());
    assertNull(noCode.loyaltyCode());
    assertEquals(200_000, noCode.finalAmount());
  }

  @Test
  void dailyReport_returnsSeparatedCapacityAndRevenueTotals() {
    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            LocalDate.of(2026, 12, 26), KennelType.SMALL, StayStatus.BOOKED))
        .thenReturn(4L);
    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            LocalDate.of(2026, 12, 26), KennelType.LARGE, StayStatus.BOOKED))
        .thenReturn(1L);

    Stay done = stay(2L, "Bong", KennelType.SMALL, "2026-12-26", 3, 600_000, StayStatus.COMPLETED);
    done.setTotalFee(90_000);
    done.setDiscount(60_000);
    done.setFinalAmount(630_000);
    when(stayRepository.findByCheckInDateAndStatusOrderByIdAsc(
            LocalDate.of(2026, 12, 26), StayStatus.COMPLETED))
        .thenReturn(List.of(done));

    DailyReportResponse report = reportService.getDailyReport("2026-12-26");
    assertEquals(4, report.smallCapacity().used());
    assertEquals(0, report.smallCapacity().remaining());
    assertEquals(1, report.largeCapacity().used());
    assertEquals(3, report.largeCapacity().remaining());
    assertEquals(1, report.completedCount());
    assertEquals(600_000, report.totalPrice());
    assertEquals(90_000, report.totalFee());
    assertEquals(60_000, report.totalDiscount());
    assertEquals(630_000, report.totalFinalAmount());

    ApiException badDate =
        assertThrows(ApiException.class, () -> reportService.getDailyReport(""));
    assertEquals(HttpStatus.BAD_REQUEST, badDate.getStatus());
  }

  private static Stay stay(
      Long id,
      String petName,
      KennelType kennelType,
      String checkInDate,
      int nights,
      int totalPrice,
      StayStatus status) {
    Stay s = new Stay();
    s.setId(id);
    s.setPetName(petName);
    s.setOwnerName("Owner");
    s.setKennelType(kennelType);
    s.setCheckInDate(LocalDate.parse(checkInDate));
    s.setNights(nights);
    s.setTotalPrice(totalPrice);
    s.setStatus(status);
    return s;
  }
}
