package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.service.MaintenanceService;
import com.driveeasy.crfms.service.ReportService;
import com.driveeasy.crfms.service.VehicleService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;

@Controller
@RequestMapping("/fleet")
public class FleetController {

    private final ReportService reportService;
    private final MaintenanceService maintenanceService;
    private final VehicleService vehicleService;

    public FleetController(
            ReportService reportService,
            MaintenanceService maintenanceService,
            VehicleService vehicleService) {
        this.reportService = reportService;
        this.maintenanceService = maintenanceService;
        this.vehicleService = vehicleService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("stats", reportService.getFleetDashboardStats());
        return "fleet-dashboard";
    }

    @GetMapping("/maintenance")
    public String showMaintenance(Model model) {
        model.addAttribute("records", maintenanceService.getAllRecords());
        model.addAttribute("vehicles", vehicleService.getAllVehicles());
        model.addAttribute("dueVehicles", maintenanceService.getVehiclesDueForMaintenance());
        model.addAttribute("today", LocalDate.now());
        return "maintenance";
    }

    @PostMapping("/maintenance/add")
    public String addMaintenance(
            @RequestParam Long vehicleId,
            @RequestParam String reason,
            @RequestParam LocalDate maintenanceDate,
            @RequestParam int mileageAtMaintenance,
            @RequestParam double cost,
            @RequestParam(required = false) Integer nextServiceMileage,
            @RequestParam(required = false) LocalDate nextServiceDate,
            @RequestParam(required = false) String notes,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            maintenanceService.addMaintenanceRecord(
                    vehicleId, reason, maintenanceDate, mileageAtMaintenance, cost,
                    nextServiceMileage, nextServiceDate, notes, principal.getName());
            redirectAttributes.addFlashAttribute(
                    "success", "Maintenance record added and vehicle marked UNDER_MAINTENANCE.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/fleet/maintenance";
    }

    @PostMapping("/maintenance/complete/{id}")
    public String completeMaintenance(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            maintenanceService.completeMaintenance(id);
            redirectAttributes.addFlashAttribute(
                    "success", "Maintenance completed. Vehicle returned to AVAILABLE status if no other tasks remain.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/fleet/maintenance";
    }
}
