package com.driveeasy.crfms.repository;

import com.driveeasy.crfms.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByCustomerId(Long customerId);
    List<Booking> findByCustomerIdOrderByIdDesc(Long customerId);
    List<Booking> findAllByOrderByIdDesc();
    List<Booking> findByStatus(Booking.BookingStatus status);
    long countByStatus(Booking.BookingStatus status);
    long countByVehicleId(Long vehicleId);

    @Query("""
        SELECT COUNT(b) > 0
        FROM Booking b
        WHERE b.vehicle.id = :vehicleId
        AND b.status IN (
            com.driveeasy.crfms.entity.Booking.BookingStatus.PENDING,
            com.driveeasy.crfms.entity.Booking.BookingStatus.CONFIRMED,
            com.driveeasy.crfms.entity.Booking.BookingStatus.ACTIVE
        )
        AND b.pickupDate < :returnDate
        AND b.returnDate > :pickupDate
    """)
    boolean hasOverlappingBooking(
            @Param("vehicleId") Long vehicleId,
            @Param("pickupDate") LocalDate pickupDate,
            @Param("returnDate") LocalDate returnDate
    );

    @Query("""
        SELECT b FROM Booking b
        WHERE b.pickupDate = :date
          AND b.status = com.driveeasy.crfms.entity.Booking.BookingStatus.CONFIRMED
    """)
    List<Booking> findTodaysPickups(@Param("date") LocalDate date);

    @Query("""
        SELECT b FROM Booking b
        WHERE b.returnDate = :date
          AND b.status = com.driveeasy.crfms.entity.Booking.BookingStatus.ACTIVE
    """)
    List<Booking> findTodaysReturns(@Param("date") LocalDate date);

    @Query("""
        SELECT b FROM Booking b
        WHERE (:branchId IS NULL OR b.pickupBranch.id = :branchId)
          AND (:fromDate IS NULL OR b.pickupDate >= :fromDate)
          AND (:toDate IS NULL OR b.returnDate <= :toDate)
        ORDER BY b.id DESC
    """)
    List<Booking> findForReport(
            @Param("branchId") Long branchId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );
}
