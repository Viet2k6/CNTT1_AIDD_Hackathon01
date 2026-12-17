package com.pawcare.service;

import com.pawcare.dto.CreateStayRequest;
import com.pawcare.entity.Stay;
import com.pawcare.exception.ApiException;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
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
  public static final int SMALL_PRICE_PER_NIGHT = 200_000;
  public static final int LARGE_PRICE_PER_NIGHT = 250_000;
  private static final Set<String> VALID_STATUSES = Set.of("BOOKED", "CANCELLED", "COMPLETED");
  private static final DateTimeFormatter STRICT_DATE_FORMAT =
      DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

  private final StayRepository stayRepository;
  private final String configuredToday;

  public StayService(
      StayRepository stayRepository,
      @Value("${pawcare.today:2026-12-20}") String configuredToday) {
    this.stayRepository = stayRepository;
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
}
