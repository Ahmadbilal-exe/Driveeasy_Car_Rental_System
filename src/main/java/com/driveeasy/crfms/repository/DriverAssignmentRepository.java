package com.driveeasy.crfms.repository;

import com.driveeasy.crfms.entity.DriverAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DriverAssignmentRepository extends JpaRepository<DriverAssignment, Long> {

    Optional<DriverAssignment> findByBookingId(Long bookingId);

    List<DriverAssignment> findByDriverIdOrderByAssignedAtDesc(Long driverId);

    @Query("""
        SELECT COUNT(da) > 0
        FROM DriverAssignment da
        WHERE da.driver.id = :driverId
          AND da.booking.id <> :excludeBookingId
          AND da.status <> com.driveeasy.crfms.entity.DriverAssignment.TripStatus.COMPLETED
          AND da.booking.status IN (
              com.driveeasy.crfms.entity.Booking.BookingStatus.PENDING,
              com.driveeasy.crfms.entity.Booking.BookingStatus.CONFIRMED,
              com.driveeasy.crfms.entity.Booking.BookingStatus.ACTIVE
          )
          AND da.booking.pickupDate < :returnDate
          AND da.booking.returnDate > :pickupDate
    """)
    boolean hasOverlappingDriverTrip(
            @Param("driverId") Long driverId,
            @Param("excludeBookingId") Long excludeBookingId,
            @Param("pickupDate") LocalDate pickupDate,
            @Param("returnDate") LocalDate returnDate
    );
}
