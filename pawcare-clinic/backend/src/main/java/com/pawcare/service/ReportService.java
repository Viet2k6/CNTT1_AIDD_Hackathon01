package com.pawcare.service;

import com.pawcare.dto.DailyReportResponse;
import com.pawcare.dto.DailyReportResponse.CapacitySummary;
import com.pawcare.dto.DailyReportResponse.KennelCapacity;
import com.pawcare.dto.DailyReportResponse.RevenueSummary;
import com.pawcare.entity.Stay;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ReportService {
  private final StayRepository stayRepository;
  private final StayService stayService;

  public ReportService(StayRepository stayRepository, StayService stayService) {
    this.stayRepository = stayRepository;
    this.stayService = stayService;
  }

  public DailyReportResponse getDailyReport(String rawDate) {
    LocalDate date = stayService.parseStrictDate(rawDate, "date");

    int smallUsed =
        (int) stayRepository.countByKennelTypeAndCheckInDateAndStatus("SMALL", date, "BOOKED");
    int largeUsed =
        (int) stayRepository.countByKennelTypeAndCheckInDateAndStatus("LARGE", date, "BOOKED");

    CapacitySummary capacity =
        new CapacitySummary(
            new KennelCapacity(smallUsed, StayService.DAILY_KENNEL_CAPACITY),
            new KennelCapacity(largeUsed, StayService.DAILY_KENNEL_CAPACITY));

    List<Stay> completedStays = stayRepository.findByCheckInDateAndStatus(date, "COMPLETED");
    int completedCount = completedStays.size();
    int baseRevenue = 0;
    int totalRescheduleFee = 0;
    int totalDiscount = 0;
    int netRevenue = 0;

    for (Stay stay : completedStays) {
      int price = stay.getTotalPrice() == null ? 0 : stay.getTotalPrice();
      int fee = stay.getTotalFee();
      int discount = stay.getDiscount();
      int effectiveFinal =
          stay.getFinalAmount() > 0 ? stay.getFinalAmount() : (price + fee - discount);

      baseRevenue += price;
      totalRescheduleFee += fee;
      totalDiscount += discount;
      netRevenue += effectiveFinal;
    }

    RevenueSummary revenue =
        new RevenueSummary(
            completedCount, baseRevenue, totalRescheduleFee, totalDiscount, netRevenue);

    return new DailyReportResponse(date, capacity, revenue);
  }
}
