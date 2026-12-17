package com.pawcare.dto;

import java.time.LocalDate;

public class DailyReportResponse {
  private LocalDate date;
  private CapacitySummary capacity;
  private RevenueSummary revenue;

  public DailyReportResponse(LocalDate date, CapacitySummary capacity, RevenueSummary revenue) {
    this.date = date;
    this.capacity = capacity;
    this.revenue = revenue;
  }

  public LocalDate getDate() {
    return date;
  }

  public CapacitySummary getCapacity() {
    return capacity;
  }

  public RevenueSummary getRevenue() {
    return revenue;
  }

  public static class KennelCapacity {
    private int used;
    private int available;
    private int limit;

    public KennelCapacity(int used, int limit) {
      this.used = used;
      this.limit = limit;
      this.available = Math.max(0, limit - used);
    }

    public int getUsed() {
      return used;
    }

    public int getAvailable() {
      return available;
    }

    public int getLimit() {
      return limit;
    }
  }

  public static class CapacitySummary {
    private KennelCapacity small;
    private KennelCapacity large;

    public CapacitySummary(KennelCapacity small, KennelCapacity large) {
      this.small = small;
      this.large = large;
    }

    public KennelCapacity getSmall() {
      return small;
    }

    public KennelCapacity getLarge() {
      return large;
    }
  }

  public static class RevenueSummary {
    private int completedCount;
    private int baseRevenue;
    private int totalRescheduleFee;
    private int totalDiscount;
    private int netRevenue;

    public RevenueSummary(
        int completedCount,
        int baseRevenue,
        int totalRescheduleFee,
        int totalDiscount,
        int netRevenue) {
      this.completedCount = completedCount;
      this.baseRevenue = baseRevenue;
      this.totalRescheduleFee = totalRescheduleFee;
      this.totalDiscount = totalDiscount;
      this.netRevenue = netRevenue;
    }

    public int getCompletedCount() {
      return completedCount;
    }

    public int getBaseRevenue() {
      return baseRevenue;
    }

    public int getTotalRescheduleFee() {
      return totalRescheduleFee;
    }

    public int getTotalDiscount() {
      return totalDiscount;
    }

    public int getNetRevenue() {
      return netRevenue;
    }
  }
}
