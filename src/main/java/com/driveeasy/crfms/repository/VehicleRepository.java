package com.driveeasy.crfms.repository;

import com.driveeasy.crfms.entity.Vehicle;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    boolean existsByRegistrationNumber(String registrationNumber);

    List<Vehicle> findByStatus(Vehicle.VehicleStatus status);

    List<Vehicle> findByBranchId(Long branchId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Vehicle v WHERE v.id = :id")
    Optional<Vehicle> findWithLockById(@Param("id") Long id);

    @Query("""
        SELECT v FROM Vehicle v
        WHERE (v.active IS NULL OR v.active = true)
          AND v.branch.active = true
          AND v.status <> com.driveeasy.crfms.entity.Vehicle.VehicleStatus.UNDER_MAINTENANCE
          AND (:city IS NULL OR :city = '' OR LOWER(v.branch.city) = LOWER(:city))
          AND (:branchId IS NULL OR v.branch.id = :branchId)
          AND (:category IS NULL OR :category = '' OR LOWER(v.category) = LOWER(:category))
          AND (:transmission IS NULL OR :transmission = '' OR LOWER(v.transmission) = LOWER(:transmission))
          AND (:maxPrice IS NULL OR v.dailyRate <= :maxPrice)
        ORDER BY v.dailyRate ASC
    """)
    List<Vehicle> searchBookableVehicles(
            @Param("city") String city,
            @Param("branchId") Long branchId,
            @Param("category") String category,
            @Param("transmission") String transmission,
            @Param("maxPrice") Double maxPrice
    );

    @Query("SELECT v FROM Vehicle v WHERE (v.active IS NULL OR v.active = true) ORDER BY v.id DESC")
    List<Vehicle> findAllActiveOrderByIdDesc();
}
