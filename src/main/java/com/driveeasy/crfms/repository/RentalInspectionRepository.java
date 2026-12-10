package com.driveeasy.crfms.repository;

import com.driveeasy.crfms.entity.RentalInspection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RentalInspectionRepository extends JpaRepository<RentalInspection, Long> {

    List<RentalInspection> findByBookingId(Long bookingId);

    Optional<RentalInspection> findByBookingIdAndInspectionType(
            Long bookingId, RentalInspection.InspectionType inspectionType);
}
