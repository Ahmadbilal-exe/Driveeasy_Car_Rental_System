package com.driveeasy.crfms.service;

import com.driveeasy.crfms.entity.MaintenanceRecord;
import com.driveeasy.crfms.entity.User;
import com.driveeasy.crfms.entity.Vehicle;
import com.driveeasy.crfms.repository.MaintenanceRecordRepository;
import com.driveeasy.crfms.repository.UserRepository;
import com.driveeasy.crfms.repository.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class MaintenanceService {

    private final MaintenanceRecordRepository maintenanceRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;

    public MaintenanceService(
            MaintenanceRecordRepository maintenanceRepository,
            VehicleRepository vehicleRepository,
            UserRepository userRepository) {
        this.maintenanceRepository = maintenanceRepository;
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
    }

    public List<MaintenanceRecord> getAllRecords() {
        return maintenanceRepository.findAllByOrderByMaintenanceDateDesc();
    }

    public List<Vehicle> getVehiclesDueForMaintenance() {
        LocalDate soon = LocalDate.now().plusDays(14);
        return vehicleRepository.findAllActiveOrderByIdDesc().stream()
                .filter(v -> v.getStatus() == Vehicle.VehicleStatus.UNDER_MAINTENANCE
                        || (v.getNextServiceMileage() != null && v.getMileage() >= v.getNextServiceMileage())
                        || (v.getNextServiceDate() != null && !v.getNextServiceDate().isAfter(soon)))
                .collect(Collectors.toList());
    }

    @Transactional
    public void addMaintenanceRecord(
            Long vehicleId,
            String reason,
            LocalDate maintenanceDate,
            int mileageAtMaintenance,
            double cost,
            Integer nextServiceMileage,
            LocalDate nextServiceDate,
            String notes,
            String createdByEmail) {

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found."));

        if (vehicle.getStatus() == Vehicle.VehicleStatus.RENTED) {
            throw new IllegalArgumentException("Cannot put a currently rented vehicle into maintenance.");
        }

        User creator = userRepository.findByEmail(createdByEmail).orElse(null);

        MaintenanceRecord record = new MaintenanceRecord();
        record.setVehicle(vehicle);
        record.setReason(reason);
        record.setMaintenanceDate(maintenanceDate != null ? maintenanceDate : LocalDate.now());
        record.setMileageAtMaintenance(mileageAtMaintenance);
        record.setCost(cost);
        record.setNextServiceMileage(nextServiceMileage);
        record.setNextServiceDate(nextServiceDate);
        record.setNotes(notes);
        record.setStatus(MaintenanceRecord.MaintenanceStatus.IN_PROGRESS);
        record.setCreatedBy(creator);
        maintenanceRepository.save(record);

        vehicle.setStatus(Vehicle.VehicleStatus.UNDER_MAINTENANCE);
        vehicle.setMileage(Math.max(vehicle.getMileage(), mileageAtMaintenance));
        vehicle.setMaintenanceInfo(reason);
        vehicle.setNextServiceMileage(nextServiceMileage);
        vehicle.setNextServiceDate(nextServiceDate);
        vehicleRepository.save(vehicle);
    }

    @Transactional
    public void completeMaintenance(Long recordId) {
        MaintenanceRecord record = maintenanceRepository.findById(recordId)
                .orElseThrow(() -> new IllegalArgumentException("Maintenance record not found."));

        if (record.getStatus() == MaintenanceRecord.MaintenanceStatus.COMPLETED) {
            throw new IllegalArgumentException("Maintenance is already completed.");
        }

        record.setStatus(MaintenanceRecord.MaintenanceStatus.COMPLETED);
        record.setCompletedAt(LocalDateTime.now());
        maintenanceRepository.save(record);

        Vehicle vehicle = record.getVehicle();
        long remainingActive = maintenanceRepository.countByVehicleIdAndStatusNot(
                vehicle.getId(), MaintenanceRecord.MaintenanceStatus.COMPLETED);

        if (remainingActive == 0 && vehicle.getStatus() == Vehicle.VehicleStatus.UNDER_MAINTENANCE) {
            vehicle.setStatus(Vehicle.VehicleStatus.AVAILABLE);
            vehicle.setMaintenanceInfo("Last service: " + record.getReason() + " (" + record.getMaintenanceDate() + ")");
            vehicleRepository.save(vehicle);
        }
    }
}
