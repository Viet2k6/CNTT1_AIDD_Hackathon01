package com.pawcare.service;

import com.pawcare.dto.CompleteStayRequest;
import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.RescheduleRequest;
import com.pawcare.dto.RescheduleResponse;
import com.pawcare.entity.RescheduleLog;
import com.pawcare.entity.Stay;
import com.pawcare.exception.ApiException;
import com.pawcare.repository.RescheduleLogRepository;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StayService {
  public static final int DAILY_KENNEL_CAPACITY = 4;
  public static final int MAX_RESCHEDULES = 2;
  public static final int SMALL_PRICE_PER_NIGHT = 200_000;
  public static final int LARGE_PRICE_PER_NIGHT = 250_000;
  public static final String VALID_LOYALTY_CODE = "PAW10";
  public static final int MAX_LOYALTY_DISCOUNT = 100_000;
  private static final Set<String> VALID_STATUSES = Set.of("BOOKED", "CANCELLED", "COMPLETED");
  private static final DateTimeFormatter STRICT_DATE_FORMAT =
      DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

  private final StayRepository stayRepository;
  private final RescheduleLogRepository rescheduleLogRepository;
  private final String configuredToday;

  public StayService(
      StayRepository stayRepository,
      RescheduleLogRepository rescheduleLogRepository,
      @Value("${pawcare.today:2026-12-20}") String configuredToday) {
    this.stayRepository = stayRepository;
    this.rescheduleLogRepository = rescheduleLogRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return parseStrictDate(configuredToday, "today");
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || rawDate.trim().isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is required (YYYY-MM-DD)");
    }
    String trimmed = rawDate.trim();
    try {
      return LocalDate.parse(trimmed, STRICT_DATE_FORMAT);
    } catch (DateTimeParseException ex) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Invalid calendar date for " + fieldName + ": " + trimmed + " (expected YYYY-MM-DD)");
    }
  }

  public List<Stay> listStays(String petName, String status) {
    String normalizedStatus = null;
    if (status != null && !status.trim().isEmpty()) {
      normalizedStatus = status.trim().toUpperCase(Locale.ROOT);
      if (!VALID_STATUSES.contains(normalizedStatus)) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Invalid status: " + status + ". Allowed values: BOOKED, CANCELLED, COMPLETED");
      }
    }

    String normalizedPetName =
        (petName == null || petName.trim().isEmpty())
            ? null
            : petName.trim().toLowerCase(Locale.ROOT);

    final String statusFilter = normalizedStatus;
    return stayRepository.findAllByOrderByIdAsc().stream()
        .filter(
            stay ->
                statusFilter == null || statusFilter.equals(stay.getStatus()))
        .filter(
            stay ->
                normalizedPetName == null
                    || (stay.getPetName() != null
                        && stay.getPetName().toLowerCase(Locale.ROOT).contains(normalizedPetName)))
        .toList();
  }

  @Transactional
  public Stay createStay(CreateStayRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request body is required");
    }

    String petName = request.getPetName() == null ? "" : request.getPetName().trim();
    String ownerName = request.getOwnerName() == null ? "" : request.getOwnerName().trim();
    if (petName.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "petName is required");
    }
    if (ownerName.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "ownerName is required");
    }

    String kennelType =
        request.getKennelType() == null
            ? ""
            : request.getKennelType().trim().toUpperCase(Locale.ROOT);
    int pricePerNight;
    if ("SMALL".equals(kennelType)) {
      pricePerNight = SMALL_PRICE_PER_NIGHT;
    } else if ("LARGE".equals(kennelType)) {
      pricePerNight = LARGE_PRICE_PER_NIGHT;
    } else {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Invalid kennelType: must be SMALL or LARGE");
    }

    LocalDate checkInDate = parseStrictDate(request.getCheckInDate(), "checkInDate");
    LocalDate today = getToday();
    if (checkInDate.isBefore(today)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "checkInDate (" + checkInDate + ") cannot be before TODAY (" + today + ")");
    }

    Integer nights = request.getNights();
    if (nights == null || nights < 1 || nights > 30) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "nights must be an integer between 1 and 30");
    }

    long bookedCount =
        stayRepository.countByKennelTypeAndCheckInDateAndStatus(kennelType, checkInDate, "BOOKED");
    if (bookedCount >= DAILY_KENNEL_CAPACITY) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Capacity full for "
              + kennelType
              + " on "
              + checkInDate
              + " (maximum "
              + DAILY_KENNEL_CAPACITY
              + " BOOKED stays)");
    }

    Stay stay = new Stay();
    stay.setPetName(petName);
    stay.setOwnerName(ownerName);
    stay.setKennelType(kennelType);
    stay.setCheckInDate(checkInDate);
    stay.setNights(nights);
    stay.setTotalPrice(pricePerNight * nights);
    stay.setStatus("BOOKED");
    stay.setRescheduleCount(0);
    stay.setTotalFee(0);
    stay.setDiscount(0);
    stay.setFinalAmount(0);
    return stayRepository.save(stay);
  }

  @Transactional
  public Stay cancelStay(Long id) {
    Stay stay =
        stayRepository
            .findById(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found with id: " + id));
    if (!"BOOKED".equals(stay.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Only BOOKED stays can be cancelled (current status: " + stay.getStatus() + ")");
    }
    stay.setStatus("CANCELLED");
    return stayRepository.save(stay);
  }

  @Transactional
  public RescheduleResponse rescheduleStay(Long id, RescheduleRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request body is required");
    }

    Stay stay =
        stayRepository
            .findById(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found with id: " + id));

    if (!"BOOKED".equals(stay.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Only BOOKED stays can be rescheduled (current status: " + stay.getStatus() + ")");
    }

    LocalDate newCheckInDate = parseStrictDate(request.getNewCheckInDate(), "newCheckInDate");
    LocalDate today = getToday();
    if (newCheckInDate.isBefore(today)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "newCheckInDate (" + newCheckInDate + ") cannot be before TODAY (" + today + ")");
    }
    LocalDate oldCheckInDate = stay.getCheckInDate();
    if (newCheckInDate.equals(oldCheckInDate)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "newCheckInDate must be different from current checkInDate (" + oldCheckInDate + ")");
    }

    if (stay.getRescheduleCount() >= MAX_RESCHEDULES) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Reschedule limit reached (maximum " + MAX_RESCHEDULES + " reschedules per stay)");
    }

    long leadDays = ChronoUnit.DAYS.between(today, oldCheckInDate);
    if (leadDays < 0) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Cannot reschedule a stay whose checkInDate ("
              + oldCheckInDate
              + ") is already before TODAY ("
              + today
              + ")");
    }

    long usedCapacity =
        stayRepository.countByKennelTypeAndCheckInDateAndStatus(
            stay.getKennelType(), newCheckInDate, "BOOKED");
    if (usedCapacity >= DAILY_KENNEL_CAPACITY) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Capacity full for "
              + stay.getKennelType()
              + " on "
              + newCheckInDate
              + " (maximum "
              + DAILY_KENNEL_CAPACITY
              + " BOOKED stays)");
    }

    int fee;
    if (leadDays >= 3) {
      fee = 0;
    } else if (leadDays >= 1) {
      fee = (int) Math.round(stay.getTotalPrice() * 0.15);
    } else {
      fee = (int) Math.round(stay.getTotalPrice() * 0.30);
    }

    stay.setCheckInDate(newCheckInDate);
    stay.setRescheduleCount(stay.getRescheduleCount() + 1);
    stay.setTotalFee(stay.getTotalFee() + fee);
    Stay updatedStay = stayRepository.save(stay);

    RescheduleLog log = new RescheduleLog();
    log.setStayId(updatedStay.getId());
    log.setOldCheckInDate(oldCheckInDate);
    log.setNewCheckInDate(newCheckInDate);
    log.setLeadDays((int) leadDays);
    log.setFee(fee);
    log.setChangedAt(today);
    rescheduleLogRepository.save(log);

    List<RescheduleLog> history = rescheduleLogRepository.findByStayIdOrderByIdAsc(updatedStay.getId());
    return new RescheduleResponse(updatedStay, fee, history);
  }

  public List<RescheduleLog> getRescheduleHistory(Long id) {
    if (!stayRepository.existsById(id)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Stay not found with id: " + id);
    }
    return rescheduleLogRepository.findByStayIdOrderByIdAsc(id);
  }

  @Transactional
  public Stay completeStay(Long id, CompleteStayRequest request) {
    Stay stay =
        stayRepository
            .findById(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found with id: " + id));

    if (!"BOOKED".equals(stay.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Only BOOKED stays can be completed (current status: " + stay.getStatus() + ")");
    }

    String rawCode = request == null ? null : request.getLoyaltyCode();
    String normalizedCode = rawCode == null ? "" : rawCode.trim();
    int discount = 0;

    if (!normalizedCode.isEmpty()) {
      if (!VALID_LOYALTY_CODE.equals(normalizedCode)) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Invalid loyaltyCode: " + normalizedCode + " (only PAW10 is supported)");
      }
      if (stay.getNights() == null || stay.getNights() < 2) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Loyalty code PAW10 requires at least 2 nights (current nights: "
                + stay.getNights()
                + ")");
      }
      discount = (int) Math.min(MAX_LOYALTY_DISCOUNT, Math.round(stay.getTotalPrice() * 0.10));
    } else {
      normalizedCode = null;
    }

    int finalAmount = stay.getTotalPrice() + stay.getTotalFee() - discount;
    stay.setDiscount(discount);
    stay.setFinalAmount(finalAmount);
    stay.setLoyaltyCode(normalizedCode);
    stay.setStatus("COMPLETED");
    return stayRepository.save(stay);
  }
}
