package com.pawcare.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "stays")
public class Stay {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "pet_name", nullable = false, length = 100)
  private String petName;

  @Column(name = "owner_name", nullable = false, length = 100)
  private String ownerName;

  @Column(name = "kennel_type", nullable = false, length = 10)
  private String kennelType;

  @Column(name = "check_in_date", nullable = false)
  private LocalDate checkInDate;

  @Column(name = "nights", nullable = false)
  private Integer nights;

  @Column(name = "total_price", nullable = false)
  private Integer totalPrice;

  @Column(name = "status", nullable = false, length = 20)
  private String status = "BOOKED";

  @Column(name = "reschedule_count", nullable = false, columnDefinition = "INT NOT NULL DEFAULT 0")
  private Integer rescheduleCount = 0;

  @Column(name = "total_fee", nullable = false, columnDefinition = "INT NOT NULL DEFAULT 0")
  private Integer totalFee = 0;

  @Column(name = "discount", nullable = false, columnDefinition = "INT NOT NULL DEFAULT 0")
  private Integer discount = 0;

  @Column(name = "final_amount", nullable = false, columnDefinition = "INT NOT NULL DEFAULT 0")
  private Integer finalAmount = 0;

  @Column(name = "loyalty_code", length = 50)
  private String loyaltyCode;

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getPetName() {
    return petName;
  }

  public void setPetName(String petName) {
    this.petName = petName;
  }

  public String getOwnerName() {
    return ownerName;
  }

  public void setOwnerName(String ownerName) {
    this.ownerName = ownerName;
  }

  public String getKennelType() {
    return kennelType;
  }

  public void setKennelType(String kennelType) {
    this.kennelType = kennelType;
  }

  public LocalDate getCheckInDate() {
    return checkInDate;
  }

  public void setCheckInDate(LocalDate checkInDate) {
    this.checkInDate = checkInDate;
  }

  public Integer getNights() {
    return nights;
  }

  public void setNights(Integer nights) {
    this.nights = nights;
  }

  public Integer getTotalPrice() {
    return totalPrice;
  }

  public void setTotalPrice(Integer totalPrice) {
    this.totalPrice = totalPrice;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Integer getRescheduleCount() {
    return rescheduleCount == null ? 0 : rescheduleCount;
  }

  public void setRescheduleCount(Integer rescheduleCount) {
    this.rescheduleCount = rescheduleCount == null ? 0 : rescheduleCount;
  }

  public Integer getTotalFee() {
    return totalFee == null ? 0 : totalFee;
  }

  public void setTotalFee(Integer totalFee) {
    this.totalFee = totalFee == null ? 0 : totalFee;
  }

  public Integer getDiscount() {
    return discount == null ? 0 : discount;
  }

  public void setDiscount(Integer discount) {
    this.discount = discount == null ? 0 : discount;
  }

  public Integer getFinalAmount() {
    return finalAmount == null ? 0 : finalAmount;
  }

  public void setFinalAmount(Integer finalAmount) {
    this.finalAmount = finalAmount == null ? 0 : finalAmount;
  }

  public String getLoyaltyCode() {
    return loyaltyCode;
  }

  public void setLoyaltyCode(String loyaltyCode) {
    this.loyaltyCode = loyaltyCode;
  }
}
