package com.driveeasy.crfms.repository;

import com.driveeasy.crfms.entity.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RatingRepository extends JpaRepository<Rating, Long> {

    Optional<Rating> findByBookingId(Long bookingId);

    boolean existsByBookingId(Long bookingId);

    List<Rating> findAllByOrderByCreatedAtDesc();

    List<Rating> findByVehicleIdOrderByCreatedAtDesc(Long vehicleId);

    @Query("SELECT COALESCE(AVG(r.score), 0) FROM Rating r WHERE r.vehicle.id = :vehicleId")
    double getAverageScoreForVehicle(@Param("vehicleId") Long vehicleId);
}
