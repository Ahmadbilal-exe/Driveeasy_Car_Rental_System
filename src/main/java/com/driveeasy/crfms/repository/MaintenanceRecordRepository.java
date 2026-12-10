package com.driveeasy.crfms.repository;

import com.driveeasy.crfms.entity.MaintenanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, Long> {

    List<MaintenanceRecord> findAllByOrderByMaintenanceDateDesc();

    List<MaintenanceRecord> findByVehicleIdOrderByMaintenanceDateDesc(Long vehicleId);

    long countByVehicleIdAndStatusNot(Long vehicleId, MaintenanceRecord.MaintenanceStatus status);

    long countByVehicleId(Long vehicleId);

    List<MaintenanceRecord> findByStatusOrderByMaintenanceDateDesc(MaintenanceRecord.MaintenanceStatus status);
}
