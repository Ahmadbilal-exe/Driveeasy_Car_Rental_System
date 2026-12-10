package com.driveeasy.crfms.service;

import com.driveeasy.crfms.entity.Branch;
import com.driveeasy.crfms.entity.Vehicle;
import com.driveeasy.crfms.repository.BookingRepository;
import com.driveeasy.crfms.repository.BranchRepository;
import com.driveeasy.crfms.repository.MaintenanceRecordRepository;
import com.driveeasy.crfms.repository.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final BranchRepository branchRepository;
    private final BookingRepository bookingRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;

    public VehicleService(
            VehicleRepository vehicleRepository,
            BranchRepository branchRepository,
            BookingRepository bookingRepository,
            MaintenanceRecordRepository maintenanceRecordRepository) {
        this.vehicleRepository = vehicleRepository;
        this.branchRepository = branchRepository;
        this.bookingRepository = bookingRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
    }

    public List<Vehicle> getAllVehicles() {
        return vehicleRepository.findAllActiveOrderByIdDesc();
    }

    public List<Vehicle> getAllVehiclesIncludingInactive() {
        return vehicleRepository.findAll();
    }

    public List<Branch> getAllBranches() {
        return branchRepository.findByActiveTrue();
    }

    public Vehicle getVehicleById(Long id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found."));
    }

    @Transactional
    public void addVehicle(Vehicle vehicle, Long branchId) {
        if (vehicle.getRegistrationNumber() == null || vehicle.getRegistrationNumber().isBlank()) {
            throw new IllegalArgumentException("Registration number is required.");
        }
        if (vehicleRepository.existsByRegistrationNumber(vehicle.getRegistrationNumber().trim())) {
            throw new IllegalArgumentException("Vehicle registration number already exists.");
        }
        if (vehicle.getDailyRate() <= 0) {
            throw new IllegalArgumentException("Daily rate must be positive.");
        }

        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new IllegalArgumentException("Branch not found."));
        if (!branch.isActive()) {
            throw new IllegalArgumentException("Selected branch is inactive.");
        }

        vehicle.setRegistrationNumber(vehicle.getRegistrationNumber().trim().toUpperCase());
        vehicle.setBranch(branch);
        vehicle.setStatus(Vehicle.VehicleStatus.AVAILABLE);
        vehicle.setActive(true);

        vehicleRepository.save(vehicle);
    }

    @Transactional
    public void updateVehicle(
            Long id,
            String brand,
            String model,
            int year,
            String category,
            String transmission,
            String fuelType,
            double dailyRate,
            int mileage,
            String imageUrl,
            Long branchId,
            String maintenanceInfo) {

        Vehicle vehicle = getVehicleById(id);
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new IllegalArgumentException("Branch not found."));

        if (dailyRate <= 0) {
            throw new IllegalArgumentException("Daily rate must be positive.");
        }

        vehicle.setBrand(brand);
        vehicle.setModel(model);
        vehicle.setYear(year);
        vehicle.setCategory(category);
        vehicle.setTransmission(transmission);
        vehicle.setFuelType(fuelType);
        vehicle.setDailyRate(dailyRate);
        vehicle.setMileage(mileage);
        vehicle.setImageUrl(imageUrl);
        vehicle.setBranch(branch);
        vehicle.setMaintenanceInfo(maintenanceInfo);

        vehicleRepository.save(vehicle);
    }

    @Transactional
    public void updateVehicleStatus(Long vehicleId, Vehicle.VehicleStatus status) {
        Vehicle vehicle = getVehicleById(vehicleId);
        vehicle.setStatus(status);
        vehicleRepository.save(vehicle);
    }

    @Transactional
    public String safeRemoveOrDeactivate(Long vehicleId) {
        Vehicle vehicle = getVehicleById(vehicleId);
        long bookingCount = bookingRepository.countByVehicleId(vehicleId);
        long maintenanceCount = maintenanceRecordRepository.countByVehicleId(vehicleId);
        if (bookingCount > 0 || maintenanceCount > 0) {
            vehicle.setActive(false);
            vehicleRepository.save(vehicle);
            return "Vehicle has booking/maintenance history and was safely deactivated.";
        } else {
            vehicleRepository.delete(vehicle);
            return "Vehicle permanently deleted (no history).";
        }
    }

    public List<Vehicle> searchAvailableVehicles(
            String city,
            Long pickupBranchId,
            LocalDate pickupDate,
            LocalDate returnDate,
            String category,
            String transmission,
            Double maxPrice) {

        List<Vehicle> candidates = vehicleRepository.searchBookableVehicles(
                city, pickupBranchId, category, transmission, maxPrice);

        if (pickupDate != null && returnDate != null && returnDate.isAfter(pickupDate)) {
            return candidates.stream()
                    .filter(v -> !bookingRepository.hasOverlappingBooking(v.getId(), pickupDate, returnDate))
                    .collect(Collectors.toList());
        }

        return candidates.stream()
                .filter(v -> v.getStatus() == Vehicle.VehicleStatus.AVAILABLE)
                .collect(Collectors.toList());
    }
}
