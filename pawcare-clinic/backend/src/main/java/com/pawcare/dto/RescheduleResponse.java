package com.pawcare.dto;

import com.pawcare.entity.RescheduleLog;
import com.pawcare.entity.Stay;
import java.util.List;

public class RescheduleResponse {
  private Stay stay;
  private int fee;
  private List<RescheduleLog> history;

  public RescheduleResponse(Stay stay, int fee, List<RescheduleLog> history) {
    this.stay = stay;
    this.fee = fee;
    this.history = history;
  }

  public Stay getStay() {
    return stay;
  }

  public int getFee() {
    return fee;
  }

  public List<RescheduleLog> getHistory() {
    return history;
  }
}
