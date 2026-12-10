package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.entity.Vehicle;
import com.driveeasy.crfms.service.VehicleService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @GetMapping
    public String showVehicles(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) Vehicle.VehicleStatus status,
            Model model) {

        List<Vehicle> vehicles = vehicleService.getAllVehicles().stream()
                .filter(v -> query == null || query.isBlank()
                        || v.getBrand().toLowerCase().contains(query.toLowerCase())
                        || v.getModel().toLowerCase().contains(query.toLowerCase())
                        || v.getRegistrationNumber().toLowerCase().contains(query.toLowerCase()))
                .filter(v -> branchId == null || v.getBranch().getId().equals(branchId))
                .filter(v -> status == null || v.getStatus() == status)
                .collect(Collectors.toList());

        model.addAttribute("vehicles", vehicles);
        model.addAttribute("branches", vehicleService.getAllBranches());
        model.addAttribute("statuses", Vehicle.VehicleStatus.values());
        model.addAttribute("query", query);
        model.addAttribute("selectedBranchId", branchId);
        model.addAttribute("selectedStatus", status);

        return "vehicles";
    }

    @PostMapping("/add")
    public String addVehicle(
            @RequestParam String registrationNumber,
            @RequestParam String brand,
            @RequestParam String model,
            @RequestParam int year,
            @RequestParam String category,
            @RequestParam String transmission,
            @RequestParam(defaultValue = "Petrol") String fuelType,
            @RequestParam double dailyRate,
            @RequestParam(required = false) String imageUrl,
            @RequestParam int mileage,
            @RequestParam Long branchId,
            @RequestParam(required = false) String maintenanceInfo,
            RedirectAttributes redirectAttributes) {

        try {
            Vehicle vehicle = new Vehicle();
            vehicle.setRegistrationNumber(registrationNumber);
            vehicle.setBrand(brand);
            vehicle.setModel(model);
            vehicle.setYear(year);
            vehicle.setCategory(category);
            vehicle.setTransmission(transmission);
            vehicle.setFuelType(fuelType);
            vehicle.setDailyRate(dailyRate);
            vehicle.setImageUrl(imageUrl);
            vehicle.setMileage(mileage);
            vehicle.setMaintenanceInfo(maintenanceInfo);

            vehicleService.addVehicle(vehicle, branchId);
            redirectAttributes.addFlashAttribute("success", "Vehicle added successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vehicles";
    }

    @PostMapping("/update/{id}")
    public String updateVehicle(
            @PathVariable Long id,
            @RequestParam String brand,
            @RequestParam String model,
            @RequestParam int year,
            @RequestParam String category,
            @RequestParam String transmission,
            @RequestParam(defaultValue = "Petrol") String fuelType,
            @RequestParam double dailyRate,
            @RequestParam int mileage,
            @RequestParam(required = false) String imageUrl,
            @RequestParam Long branchId,
            @RequestParam(required = false) String maintenanceInfo,
            RedirectAttributes redirectAttributes) {

        try {
            vehicleService.updateVehicle(
                    id, brand, model, year, category, transmission, fuelType,
                    dailyRate, mileage, imageUrl, branchId, maintenanceInfo);
            redirectAttributes.addFlashAttribute("success", "Vehicle updated successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vehicles";
    }

    @PostMapping("/status/{id}")
    public String updateStatus(
            @PathVariable Long id,
            @RequestParam Vehicle.VehicleStatus status,
            RedirectAttributes redirectAttributes) {

        try {
            vehicleService.updateVehicleStatus(id, status);
            redirectAttributes.addFlashAttribute("success", "Vehicle status updated successfully.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vehicles";
    }

    @PostMapping("/remove/{id}")
    public String removeVehicle(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            String msg = vehicleService.safeRemoveOrDeactivate(id);
            redirectAttributes.addFlashAttribute("success", msg);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vehicles";
    }
}
