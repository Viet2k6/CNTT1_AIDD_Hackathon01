package com.pawcare.repository;

import com.pawcare.entity.Stay;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StayRepository extends JpaRepository<Stay, Long> {
  List<Stay> findAllByOrderByIdAsc();

  long countByKennelTypeAndCheckInDateAndStatus(
      String kennelType, LocalDate checkInDate, String status);

  List<Stay> findByCheckInDateAndStatus(LocalDate checkInDate, String status);
}
