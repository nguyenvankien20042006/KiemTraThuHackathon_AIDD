package com.pawcare.service;

import com.pawcare.dto.CompleteStayRequest;
import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.RescheduleLogResponse;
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
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StayService {

  public static final int MAX_CAPACITY_PER_TYPE = 4;
  public static final int MIN_NIGHTS = 1;
  public static final int MAX_NIGHTS = 30;
  public static final int MAX_RESCHEDULES = 2;
  public static final String PAW10_CODE = "PAW10";
  public static final int PAW10_MAX_DISCOUNT = 100_000;

  private final StayRepository stayRepository;
  private final RescheduleLogRepository rescheduleLogRepository;
  private final TodayProvider todayProvider;

  public StayService(
      StayRepository stayRepository,
      RescheduleLogRepository rescheduleLogRepository,
      TodayProvider todayProvider) {
    this.stayRepository = stayRepository;
    this.rescheduleLogRepository = rescheduleLogRepository;
    this.todayProvider = todayProvider;
  }

  @Transactional(readOnly = true)
  public List<StayResponse> listStays(String rawPetName, String rawStatus) {
    String normalizedPetName = normalizeOptionalLikePattern(rawPetName);
    StayStatus status =
        (rawStatus == null || rawStatus.trim().isEmpty()) ? null : StayStatus.fromRaw(rawStatus);
    return stayRepository.searchStays(normalizedPetName, status).stream()
        .map(StayResponse::from)
        .toList();
  }

  @Transactional
  public StayResponse createStay(CreateStayRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request body is required");
    }
    String petName = requireNonBlankText(request.petName(), "petName", 100);
    String ownerName = requireNonBlankText(request.ownerName(), "ownerName", 100);
    KennelType kennelType = KennelType.fromRaw(request.kennelType());
    LocalDate checkInDate = DateValidation.parseStrictDate(request.checkInDate(), "checkInDate");
    LocalDate today = todayProvider.getToday();
    if (checkInDate.isBefore(today)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "checkInDate cannot be before system date " + today);
    }
    Integer nights = request.nights();
    if (nights == null || nights < MIN_NIGHTS || nights > MAX_NIGHTS) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "nights must be an integer between 1 and 30");
    }

    long usedCapacity =
        stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            checkInDate, kennelType, StayStatus.BOOKED);
    if (usedCapacity >= MAX_CAPACITY_PER_TYPE) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          kennelType + " kennels are at full capacity (4/4) on " + checkInDate);
    }

    Stay stay = new Stay();
    stay.setPetName(petName);
    stay.setOwnerName(ownerName);
    stay.setKennelType(kennelType);
    stay.setCheckInDate(checkInDate);
    stay.setNights(nights);
    stay.setTotalPrice(kennelType.getPricePerNight() * nights);
    stay.setStatus(StayStatus.BOOKED);
    stay.setRescheduleCount(0);
    stay.setTotalFee(0);
    stay.setDiscount(0);

    return StayResponse.from(stayRepository.save(stay));
  }

  @Transactional
  public StayResponse cancelStay(Long stayId) {
    Stay stay = findStayOrThrow(stayId);
    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be cancelled");
    }
    stay.setStatus(StayStatus.CANCELLED);
    return StayResponse.from(stayRepository.save(stay));
  }

  @Transactional
  public RescheduleResponse rescheduleStay(Long stayId, RescheduleStayRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request body is required");
    }
    LocalDate newDate = DateValidation.parseStrictDate(request.newDate(), "newDate");
    Stay stay = findStayOrThrow(stayId);
    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be rescheduled");
    }

    LocalDate today = todayProvider.getToday();
    LocalDate oldDate = stay.getCheckInDate();
    if (newDate.equals(oldDate)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "newDate must be different from current checkInDate");
    }
    if (newDate.isBefore(today)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "newDate cannot be before system date " + today);
    }

    long daysBefore = ChronoUnit.DAYS.between(today, oldDate);
    if (daysBefore < 0) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Cannot reschedule a stay past its check-in date");
    }
    if (stay.getRescheduleCount() >= MAX_RESCHEDULES) {
      throw new ApiException(HttpStatus.CONFLICT, "Maximum reschedule limit (2) reached");
    }

    long usedCapacity =
        stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            newDate, stay.getKennelType(), StayStatus.BOOKED);
    if (usedCapacity >= MAX_CAPACITY_PER_TYPE) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          stay.getKennelType() + " kennels are at full capacity (4/4) on " + newDate);
    }

    int fee = calculateRescheduleFee(stay.getTotalPrice(), daysBefore);
    stay.setCheckInDate(newDate);
    stay.setRescheduleCount(stay.getRescheduleCount() + 1);
    stay.setTotalFee(stay.getTotalFee() + fee);
    Stay savedStay = stayRepository.save(stay);

    RescheduleLog log = new RescheduleLog(savedStay, oldDate, newDate, daysBefore, fee, today);
    rescheduleLogRepository.save(log);

    List<RescheduleLogResponse> history =
        rescheduleLogRepository.findByStayIdOrderByIdAsc(stayId).stream()
            .map(RescheduleLogResponse::from)
            .toList();
    return new RescheduleResponse(StayResponse.from(savedStay), fee, history);
  }

  @Transactional(readOnly = true)
  public List<RescheduleLogResponse> getRescheduleHistory(Long stayId) {
    findStayOrThrow(stayId);
    return rescheduleLogRepository.findByStayIdOrderByIdAsc(stayId).stream()
        .map(RescheduleLogResponse::from)
        .toList();
  }

  @Transactional
  public StayResponse completeStay(Long stayId, CompleteStayRequest request) {
    Stay stay = findStayOrThrow(stayId);
    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be completed");
    }

    String rawCode = request == null ? null : request.loyaltyCode();
    String loyaltyCode = (rawCode == null || rawCode.trim().isEmpty()) ? null : rawCode.trim();
    int discount = 0;

    if (loyaltyCode != null) {
      if (!PAW10_CODE.equals(loyaltyCode)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid loyaltyCode: " + loyaltyCode);
      }
      if (stay.getNights() < 2) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "PAW10 requires a stay of at least 2 nights");
      }
      discount = Math.min(PAW10_MAX_DISCOUNT, (int) Math.round(stay.getTotalPrice() * 0.10));
    }

    int finalAmount = stay.getTotalPrice() + stay.getTotalFee() - discount;
    stay.setStatus(StayStatus.COMPLETED);
    stay.setLoyaltyCode(loyaltyCode);
    stay.setDiscount(discount);
    stay.setFinalAmount(finalAmount);

    return StayResponse.from(stayRepository.save(stay));
  }

  private Stay findStayOrThrow(Long stayId) {
    return stayRepository
        .findById(stayId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found: " + stayId));
  }

  private static int calculateRescheduleFee(int totalPrice, long daysBefore) {
    if (daysBefore == 0) {
      return (int) Math.round(totalPrice * 0.30);
    }
    if (daysBefore == 1 || daysBefore == 2) {
      return (int) Math.round(totalPrice * 0.15);
    }
    return 0;
  }

  private static String requireNonBlankText(String value, String fieldName, int maxLength) {
    if (value == null || value.trim().isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must not be blank");
    }
    String trimmed = value.trim();
    if (trimmed.length() > maxLength) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, fieldName + " must be at most " + maxLength + " characters");
    }
    return trimmed;
  }

  private static String normalizeOptionalLikePattern(String value) {
    if (value == null || value.trim().isEmpty()) {
      return null;
    }
    return value
        .trim()
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_");
  }
}
